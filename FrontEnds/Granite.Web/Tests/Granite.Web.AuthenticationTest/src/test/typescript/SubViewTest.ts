//////////////////////////////////////////////////////////////////////////////
// Granite.Web.AuthenticationTest
//////////////////////////////////////////////////////////////////////////////

import { describe, expect, it }                       from "vitest";
import { subViewOf }                                  from "granite.web.authentication/Authentication";
import type { FrontEndOutput }                        from "strata.frontendcontroller.service/RequestReply";
import { KEYS, managerFor, scriptedFrontEnd, sessionOutput } from "./TestSupport";

function withSubViews(subViews: Record<string,string>): FrontEndOutput
{
    return { ...sessionOutput(true,"alice",["ROLE_USER"]), subViews } as FrontEndOutput;
}

function selected(): FrontEndOutput
{
    return { userId: null, source: "Session.Current", destination: "SessionView", command: "SelectSubView", status: "SELECTED" } as FrontEndOutput;
}

describe("subViewOf",() =>
{
    it("returns the stored section when it is known, otherwise the fallback",() =>
    {
        const sections = ["system","metrics"] as const;

        expect(subViewOf("metrics",sections,"system")).toBe("metrics");
        expect(subViewOf("unknown",sections,"system")).toBe("system");
        expect(subViewOf(undefined,sections,"system")).toBe("system");
    });
});

describe("AuthenticationManager.selectSubView",() =>
{
    it("restores the sub-views from the session",async () =>
    {
        const manager = managerFor(scriptedFrontEnd().respond(KEYS.current,() => withSubViews({ home: "metrics" })));

        await manager.restore();

        expect(manager.getState().subViews).toEqual({ home: "metrics" });
    });

    it("selects at once and saves the selection in the session",async () =>
    {
        const frontEnd = scriptedFrontEnd().respond(KEYS.current,() => withSubViews({})).respond(KEYS.subView,() => selected());
        const manager  = managerFor(frontEnd);

        await manager.restore();

        const saving: Promise<void> = manager.selectSubView("help","chat");

        expect(manager.getState().subViews).toEqual({ help: "chat" });

        await saving;

        expect(frontEnd.callsFor(KEYS.subView).map(call => [call.payload.subView,call.payload.subViewValue])).toEqual([["help","chat"]]);
    });

    it("does not send an unchanged selection",async () =>
    {
        const frontEnd = scriptedFrontEnd().respond(KEYS.current,() => withSubViews({ home: "metrics" })).respond(KEYS.subView,() => selected());
        const manager  = managerFor(frontEnd);

        await manager.restore();
        await manager.selectSubView("home","metrics");

        expect(frontEnd.callsFor(KEYS.subView)).toHaveLength(0);
    });

    it("keeps the local selection when saving fails",async () =>
    {
        const frontEnd = scriptedFrontEnd().respond(KEYS.current,() => withSubViews({})).respond(KEYS.subView,() => new Error("down"));
        const manager  = managerFor(frontEnd);

        await manager.restore();
        await manager.selectSubView("home","metrics");

        expect(manager.getState()).toMatchObject({ status: "authenticated", subViews: { home: "metrics" } });
    });

    it("ignores a selection while anonymous",async () =>
    {
        const frontEnd = scriptedFrontEnd();
        const manager  = managerFor(frontEnd);

        await manager.restore();
        await manager.selectSubView("home","metrics");

        expect(manager.getState().subViews).toEqual({});
        expect(frontEnd.callsFor(KEYS.subView)).toHaveLength(0);
    });
});

//////////////////////////////////////////////////////////////////////////////
