//////////////////////////////////////////////////////////////////////////////
// Granite.Web.AuthenticationTest
//////////////////////////////////////////////////////////////////////////////

import { describe, expect, it }     from "vitest";
import { screen, waitFor }          from "@testing-library/react";
import userEvent                    from "@testing-library/user-event";
import { LoginForm }                from "granite.web.authentication/Login";
import { authenticationFor, codeRequiredOutput, KEYS, managerFor, refusedOutput, scriptedFrontEnd,
         sessionOutput }            from "./TestSupport";
import { renderWithAuthentication } from "./RenderSupport";

const DESTINATION: string = "a•••@example.com";

function twoFactorFrontEnd()
{
    return scriptedFrontEnd()
        .respond(KEYS.login,() => codeRequiredOutput(DESTINATION))
        .respond(KEYS.verify,(payload) =>
            payload.loginCode === "123456"
                ? sessionOutput(true,null,["ROLE_USER"])
                : codeRequiredOutput(null,"incorrect code"));
}

describe("Two-factor login",() =>
{
    it("asks for a code after a correct password, then authenticates",async () =>
    {
        const frontEnd = twoFactorFrontEnd();
        const manager  = managerFor(frontEnd);

        await manager.restore();

        const step = await manager.login("alice","secret");

        expect(step).toEqual({ codeRequired: true, codeDestination: DESTINATION });
        expect(manager.getState().status).toBe("anonymous");

        const verified = await manager.verifyLoginCode("123456");

        expect(verified).toEqual({ codeRequired: false });
        expect(manager.getState().status).toBe("authenticated");
        expect(manager.getState().userName).toBe("alice");
        expect(frontEnd.callsFor(KEYS.verify)[0].payload).toMatchObject({ loginCode: "123456" });
    });

    it("keeps asking after an incorrect code",async () =>
    {
        const manager = managerFor(twoFactorFrontEnd());

        await manager.restore();
        await manager.login("alice","secret");

        const step = await manager.verifyLoginCode("000000");

        expect(step).toEqual({ codeRequired: true, message: "incorrect code" });
        expect(manager.getState().status).toBe("anonymous");
        expect(manager.getState().error).toBe("incorrect code");
    });

    it("fails when the code step ends",async () =>
    {
        const frontEnd = twoFactorFrontEnd().respond(KEYS.verify,() => sessionOutput(false));
        const manager  = managerFor(frontEnd);

        await manager.restore();
        await manager.login("alice","secret");

        await expect(manager.verifyLoginCode("123456")).rejects.toThrow("Login failed");
        expect(manager.getState().status).toBe("anonymous");
    });

    it("reports a missing two-factor setup",async () =>
    {
        const frontEnd =
            scriptedFrontEnd()
                .respond(KEYS.login,() => refusedOutput("Two-factor authentication is not set up for this account"));
        const manager  = managerFor(frontEnd);

        await manager.restore();

        await expect(manager.login("alice","secret")).rejects.toThrow("Two-factor authentication is not set up for this account");
    });

    it("lets an exempt account in with its password only",async () =>
    {
        const manager = managerFor(scriptedFrontEnd());

        await manager.restore();

        expect(await manager.login("guest","secret")).toEqual({ codeRequired: false });
        expect(manager.getState().status).toBe("authenticated");
    });

    it("walks the form through the code step",async () =>
    {
        const frontEnd = twoFactorFrontEnd();

        renderWithAuthentication(authenticationFor(frontEnd),"/",<LoginForm returnTo="/" />);

        await userEvent.type(await screen.findByLabelText(/User name/),"alice");
        await userEvent.type(screen.getByLabelText(/Password/),"secret");
        await userEvent.click(screen.getByRole("button",{ name: "Login" }));

        expect(await screen.findByText(new RegExp(DESTINATION))).toBeTruthy();

        await userEvent.type(screen.getByLabelText(/Security code/),"000000");
        await userEvent.click(screen.getByRole("button",{ name: "Verify" }));

        expect((await screen.findByRole("alert")).textContent).toContain("incorrect code");

        await userEvent.clear(screen.getByLabelText(/Security code/));
        await userEvent.type(screen.getByLabelText(/Security code/),"123456");
        await userEvent.click(screen.getByRole("button",{ name: "Verify" }));

        await waitFor(() => expect(frontEnd.callsFor(KEYS.verify)).toHaveLength(2));
    });

    it("goes back to the password form",async () =>
    {
        renderWithAuthentication(authenticationFor(twoFactorFrontEnd()),"/",<LoginForm returnTo="/" />);

        await userEvent.type(await screen.findByLabelText(/User name/),"alice");
        await userEvent.type(screen.getByLabelText(/Password/),"secret");
        await userEvent.click(screen.getByRole("button",{ name: "Login" }));
        await userEvent.click(await screen.findByRole("button",{ name: "Back" }));

        expect(await screen.findByLabelText(/Password/)).toBeTruthy();
        expect(screen.queryByLabelText(/Security code/)).toBeNull();
    });
});

//////////////////////////////////////////////////////////////////////////////
