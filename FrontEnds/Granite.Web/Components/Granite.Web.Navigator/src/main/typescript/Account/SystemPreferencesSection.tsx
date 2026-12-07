//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Navigator
//////////////////////////////////////////////////////////////////////////////

import type { ReactElement }                     from "react";
import { Alert, NumberInput, Paper, SimpleGrid,
         Text, Title }                            from "@mantine/core";
import { hasAuthority, useAuthentication }        from "granite.web.authentication/Authentication";
import { usePreference, usePreferences }          from "granite.web.account/Preference";
import { SYSTEM_PREFERENCES, numberIn }           from "granite.web.systemdescriptor/PodLog";

export const SYSTEM_LOG_HISTORY: string = SYSTEM_PREFERENCES.history.key;

interface ISystemPreferenceProps
{
    readonly name:        keyof typeof SYSTEM_PREFERENCES;
    readonly label:       string;
    readonly description: string;
    readonly step?:       number;
}

function SystemPreference(props: ISystemPreferenceProps): ReactElement
{
    const definition                  = SYSTEM_PREFERENCES[props.name];
    const { status }                  = usePreferences();
    const [stored, save, preference]  = usePreference<number>(definition.key);

    const handleChange = (value: string | number): void =>
    {
        const next: number = typeof value === "number" ? value : Number(value);

        if (Number.isFinite(next) && next >= definition.min && next <= definition.max && Math.round(next) !== stored)
            void save(Math.round(next));
    };

    return (
        <div>
            <NumberInput
                label={props.label}
                description={props.description + " (" + definition.min + " to " + definition.max + ")"}
                min={definition.min}
                max={definition.max}
                step={props.step ?? 1}
                clampBehavior="blur"
                allowDecimal={false}
                thousandSeparator=","
                value={numberIn(stored,definition.min,definition.max,definition.fallback)}
                onChange={handleChange}
                disabled={status !== "ready"}
            />
            {preference.error && <Alert color="red" mt="xs">{preference.error}</Alert>}
        </div>
    );
}

export function SystemPreferencesSection(): ReactElement
{
    const { state }         = useAuthentication();
    const admin: boolean    = hasAuthority(state,"ROLE_ADMIN");

    return (
        <Paper p="md" withBorder>
            <Title order={4} mb="sm">System</Title>
            <SystemPreference name="refreshSeconds" label="Refresh interval (seconds)"
                              description="How often the System view checks the system again; 0 turns it off" />
            {admin && (
                <>
                    <Text fw={600} size="sm" mt="lg" mb="xs">Tail Pod Log windows</Text>
                    <SimpleGrid cols={{ base: 1, sm: 2 }} spacing="md">
                        <SystemPreference name="rows" label="Displayed rows"
                                          description="Rows a new window shows; the slider and the resize grip save it" />
                        <SystemPreference name="width" label="Window width (pixels)" step={20}
                                          description="Width of a new window; the resize grip saves it" />
                        <SystemPreference name="rowsMin" label="Rows slider minimum"
                                          description="Smallest value of the rows slider" />
                        <SystemPreference name="rowsMax" label="Rows slider maximum"
                                          description="Largest value of the rows slider" />
                        <SystemPreference name="pollSeconds" label="Poll interval (seconds)"
                                          description="How often an open window fetches new lines" />
                        <SystemPreference name="history" label="Log history (lines)" step={500}
                                          description="Lines a window keeps for scrolling back and searching" />
                    </SimpleGrid>
                </>
            )}
        </Paper>
    );
}

//////////////////////////////////////////////////////////////////////////////
