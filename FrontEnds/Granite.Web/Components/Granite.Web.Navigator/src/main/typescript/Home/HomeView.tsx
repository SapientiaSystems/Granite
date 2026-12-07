//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Navigator
//////////////////////////////////////////////////////////////////////////////

import type { ReactElement }              from "react";
import { ActionIcon, Group, Stack, Tabs, Text,
         useComputedColorScheme }         from "@mantine/core";
import { useDisclosure }                  from "@mantine/hooks";
import { useSearchParams }                from "react-router-dom";
import { SystemView }                     from "granite.web.systemdescriptor/System";
import { usePreference }                  from "granite.web.account/Preference";
import { SYSTEM_PREFERENCES, refreshSecondsOf } from "granite.web.systemdescriptor/PodLog";
import type { IPodLogSettings }           from "granite.web.systemdescriptor/PodLog";
import { MetricsView }                    from "./MetricsView";
import { homeSections, homeViewOf, HOME_VIEW_PARAMETER } from "./HomeSections";
import type { HomeViewName }              from "./HomeSections";

export interface IHomeViewProps
{
    readonly service?: string;
}

export function HomeView(props: IHomeViewProps): ReactElement
{
    const [parameters, setParameters] = useSearchParams();
    const [opened, { toggle }]        = useDisclosure(true);
    const isDark: boolean             = useComputedColorScheme("light") === "dark";
    const selected: HomeViewName      = homeViewOf(parameters.get(HOME_VIEW_PARAMETER));
    const [refreshSeconds]            = usePreference<number>(SYSTEM_PREFERENCES.refreshSeconds.key);
    const [history]                   = usePreference<number>(SYSTEM_PREFERENCES.history.key);
    const [rowsMin]                   = usePreference<number>(SYSTEM_PREFERENCES.rowsMin.key);
    const [rowsMax]                   = usePreference<number>(SYSTEM_PREFERENCES.rowsMax.key);
    const [rows, saveRows]            = usePreference<number>(SYSTEM_PREFERENCES.rows.key);
    const [width, saveWidth]          = usePreference<number>(SYSTEM_PREFERENCES.width.key);
    const [pollSeconds]               = usePreference<number>(SYSTEM_PREFERENCES.pollSeconds.key);

    function handleLogSettingsChange(change: Partial<IPodLogSettings>): void
    {
        if (change.rows !== undefined && change.rows !== rows)
            void saveRows(change.rows);

        if (change.width !== undefined && change.width !== width)
            void saveWidth(change.width);
    }

    const sidebarBg: string = isDark ? "#3a3a3a" : "#e8e8e8";
    const viewBg:    string = isDark ? "#3e3e3e" : "#ffffff";
    const iconColor: string = isDark ? "#c1c2c5" : "#495057";

    function handleTabChange(value: string | null): void
    {
        const next: URLSearchParams = new URLSearchParams(parameters);

        if (homeViewOf(value) === "system")
            next.delete(HOME_VIEW_PARAMETER);
        else
            next.set(HOME_VIEW_PARAMETER,homeViewOf(value));

        setParameters(next);
    }

    return (
        <Stack gap={0} className="view-container">
            <Group gap="sm" px="sm" py={6} className="view-toolbar">
                <ActionIcon variant="subtle" size="lg" aria-label="Toggle Home menu" onClick={toggle}>
                    <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24"
                         fill="none" stroke={iconColor} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                        <line x1="3" y1="6" x2="21" y2="6" />
                        <line x1="3" y1="12" x2="21" y2="12" />
                        <line x1="3" y1="18" x2="21" y2="18" />
                    </svg>
                </ActionIcon>
            </Group>

            <Group align="stretch" gap={0} wrap="nowrap" style={{ flex: 1, minHeight: 0 }}>
                <nav style={{ width: opened ? 280 : 0, overflow: "hidden", transition: "width 200ms ease", flexShrink: 0, background: sidebarBg }}>
                    <div style={{ width: 280 }}>
                        <Tabs orientation="vertical" variant="unstyled" value={selected} onChange={handleTabChange}
                              styles={{ list: { width: "100%" } }}>
                            <Tabs.List>
                                {homeSections.map(section =>
                                {
                                    const isActive: boolean = section.view === selected;

                                    return (
                                        <Tabs.Tab key={section.view} value={section.view} py="md" px="lg"
                                                  style={{
                                                      width:      "100%",
                                                      borderLeft: "4px solid " + (isActive ? "#5d8abf" : "transparent"),
                                                      background: isActive ? "rgba(93, 138, 191, 0.1)" : "transparent",
                                                      textAlign:  "left",
                                                      transition: "background 0.15s, border-color 0.15s",
                                                  }}>
                                            <Text size="sm" fw={isActive ? 600 : 400} c={isActive ? "#5d8abf" : undefined}>{section.name}</Text>
                                            <Text size="xs" c="dimmed">{section.description}</Text>
                                        </Tabs.Tab>
                                    );
                                })}
                            </Tabs.List>
                        </Tabs>
                    </div>
                </nav>

                {selected === "metrics" && <MetricsView service={props.service} style={{ background: viewBg }} />}
                {selected === "system" && <SystemView service={props.service} refreshSeconds={refreshSecondsOf(refreshSeconds)}
                                                         logSettings={{ history, rowsMin, rowsMax, rows, width, pollSeconds }}
                                                         onLogSettingsChange={handleLogSettingsChange}
                                                         style={{ background: viewBg }} />}
            </Group>
        </Stack>
    );
}

//////////////////////////////////////////////////////////////////////////////
