//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Navigator
//////////////////////////////////////////////////////////////////////////////

import type { ReactElement }                  from "react";
import { Alert, NumberInput, Paper, Text, Title } from "@mantine/core";
import { hasAuthority, useAuthentication }     from "granite.web.authentication/Authentication";
import { usePreference, usePreferences }       from "granite.web.account/Preference";
import { DEFAULT_LOG_HISTORY, MAX_LOG_HISTORY,
         MIN_LOG_HISTORY, logHistoryOf }        from "granite.web.systemdescriptor/PodLog";

export const SYSTEM_LOG_HISTORY: string = "granite.systemLogHistory";

export function SystemPreferencesSection(): ReactElement | null
{
    const { state }                      = useAuthentication();
    const { status }                     = usePreferences();
    const [stored, setHistory, history]  = usePreference<number>(SYSTEM_LOG_HISTORY);

    if (!hasAuthority(state,"ROLE_ADMIN"))
    {
        return null;
    }

    const save = (value: string | number): void =>
    {
        const next: number = typeof value === "number" ? value : Number(value);

        if (Number.isFinite(next) && next >= MIN_LOG_HISTORY && next <= MAX_LOG_HISTORY)
            void setHistory(Math.round(next));
    };

    return (
        <Paper p="md" withBorder>
            <Title order={4} mb="sm">System</Title>
            <NumberInput
                label="Pod log history"
                description={"Lines a Tail Pod Log window keeps for scrolling back and searching (" + MIN_LOG_HISTORY + " to " + MAX_LOG_HISTORY + ")"}
                min={MIN_LOG_HISTORY}
                max={MAX_LOG_HISTORY}
                step={500}
                clampBehavior="blur"
                allowDecimal={false}
                thousandSeparator=","
                value={stored == null ? DEFAULT_LOG_HISTORY : logHistoryOf(stored)}
                onChange={save}
                disabled={status !== "ready"}
            />
            <Text size="xs" c="dimmed" mt={4}>Applies to newly opened log windows and trims open ones.</Text>
            {history.error && <Alert color="red" mt="sm">{history.error}</Alert>}
        </Paper>
    );
}

//////////////////////////////////////////////////////////////////////////////
