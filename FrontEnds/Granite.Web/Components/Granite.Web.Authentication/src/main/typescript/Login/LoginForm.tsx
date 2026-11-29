//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Authentication
//////////////////////////////////////////////////////////////////////////////

import { useEffect, useState }                                   from "react";
import type { FormEvent, ReactElement }                          from "react";
import { Alert, Button, Divider, Group, Loader, PasswordInput, Stack,
         Text, TextInput }                                       from "@mantine/core";
import { useAuthentication }                                     from "../Authentication/AuthenticationContext";
import type { ILoginMethods, ILoginStep }                        from "../Authentication/ISessionService";

export interface ILoginFormProps
{
    returnTo:    string;
    onLoggedIn?: () => void;
}

export function LoginForm({ returnTo, onLoggedIn }: ILoginFormProps): ReactElement
{
    const { getLoginMethods, login, startOktaLogin,
            verifyLoginCode }                        = useAuthentication();
    const [methods, setMethods]                      = useState<ILoginMethods | null>(null);
    const [loadFailed, setLoadFailed]                = useState<boolean>(false);
    const [userName, setUserName]                    = useState<string>("");
    const [password, setPassword]                    = useState<string>("");
    const [error, setError]                          = useState<string | null>(null);
    const [busy, setBusy]                            = useState<boolean>(false);
    const [codeStep, setCodeStep]                    = useState<ILoginStep | null>(null);
    const [code, setCode]                            = useState<string>("");

    useEffect(() =>
    {
        let active: boolean = true;

        getLoginMethods().then(
            (loaded: ILoginMethods) => { if (active) setMethods(loaded); },
            () => { if (active) setLoadFailed(true); });

        return () => { active = false; };
    },[getLoginMethods]);

    const attempt = async (action: () => Promise<ILoginStep | void>): Promise<void> =>
    {
        setError(null);
        setBusy(true);

        try
        {
            const step: ILoginStep | void = await action();

            if (step && step.codeRequired)
            {
                setCodeStep(step);
                setCode("");

                if (step.message)
                    setError(step.message);

                return;
            }

            setCodeStep(null);
            onLoggedIn?.();
        }
        catch (failure)
        {
            setCodeStep(null);
            setCode("");
            setError(failure instanceof Error ? failure.message : "Login failed");
        }
        finally
        {
            setBusy(false);
        }
    };

    const onSubmit = (event: FormEvent<HTMLFormElement>): void =>
    {
        event.preventDefault();
        void attempt(() => login(userName,password));
    };

    const onSubmitCode = (event: FormEvent<HTMLFormElement>): void =>
    {
        event.preventDefault();
        void attempt(() => verifyLoginCode(code.trim()));
    };

    const onBack = (): void =>
    {
        setCodeStep(null);
        setCode("");
        setPassword("");
        setError(null);
    };

    if (loadFailed)
        return <Alert color="red" role="alert">Unable to load login options</Alert>;

    if (!methods)
        return <Loader aria-label="Loading login options" />;

    if (!methods.passwordEnabled && !methods.oktaEnabled)
        return <Text>No login method is enabled.</Text>;

    if (codeStep)
        return (
            <Stack gap="md">
                {error && <Alert color="red" role="alert">{error}</Alert>}
                <form onSubmit={onSubmitCode}>
                    <Stack gap="md">
                        <Text>
                            Enter the security code sent to {codeStep.codeDestination ?? "your contact address"}.
                        </Text>
                        <TextInput
                            label="Security code"
                            autoComplete="one-time-code"
                            inputMode="numeric"
                            maxLength={6}
                            required
                            value={code}
                            onChange={(event) => setCode(event.currentTarget.value.replace(/[^0-9]/g,""))}
                        />
                        <Group grow>
                            <Button variant="default" disabled={busy} onClick={onBack}>
                                Back
                            </Button>
                            <Button type="submit" loading={busy} disabled={code.length !== 6}>
                                Verify
                            </Button>
                        </Group>
                        <Text size="sm" c="dimmed">To get a new code, go back and sign in again.</Text>
                    </Stack>
                </form>
            </Stack>
        );

    return (
        <Stack gap="md">
            {error && <Alert color="red" role="alert">{error}</Alert>}
            {methods.passwordEnabled &&
                <form onSubmit={onSubmit}>
                    <Stack gap="md">
                        <TextInput
                            label="User name"
                            autoComplete="username"
                            required
                            value={userName}
                            onChange={(event) => setUserName(event.currentTarget.value)}
                        />
                        <PasswordInput
                            label="Password"
                            autoComplete="current-password"
                            required
                            value={password}
                            onChange={(event) => setPassword(event.currentTarget.value)}
                        />
                        <Button type="submit" loading={busy} disabled={!userName || !password}>
                            Login
                        </Button>
                    </Stack>
                </form>}
            {methods.passwordEnabled && methods.oktaEnabled && <Divider label="or" labelPosition="center" />}
            {methods.oktaEnabled &&
                <Button variant="default" loading={busy} onClick={() => { void attempt(() => startOktaLogin(returnTo)); }}>
                    Login with Okta
                </Button>}
        </Stack>
    );
}

//////////////////////////////////////////////////////////////////////////////
