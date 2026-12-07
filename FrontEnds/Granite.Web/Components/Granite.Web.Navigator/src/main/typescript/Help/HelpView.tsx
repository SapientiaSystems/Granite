//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Navigator
//////////////////////////////////////////////////////////////////////////////

import type { ReactElement }                   from "react";
import { ActionIcon, Group, Stack, Tabs, Text,
         Title, useComputedColorScheme }       from "@mantine/core";
import { useDisclosure }                       from "@mantine/hooks";
import { FeedbackView }                        from "granite.web.feedback/Feedback";
import { SurveyView }                          from "granite.web.survey/Survey";
import { ContentSearchView }                   from "granite.web.content/Search";
import { AgentChatView }                       from "granite.web.agent/Chat";
import { useSubView }                          from "granite.web.authentication/Authentication";
import { AgGridReact }                         from "ag-grid-react";
import { AllCommunityModule, ModuleRegistry,
         themeQuartz }                         from "ag-grid-community";
import type { ColDef, Theme }                  from "ag-grid-community";

ModuleRegistry.registerModules([AllCommunityModule]);

const gridTheme: Theme = themeQuartz.withParams({ columnBorder: true, headerBackgroundColor: "#e8e8e8" });

export type HelpViewName = "search" | "chat" | "feedback" | "survey" | "diagnostics" | "about";

interface IHelpSection
{
    readonly view:        HelpViewName;
    readonly name:        string;
    readonly description: string;
}

interface IDiagnosticCheck
{
    readonly status:      string;
    readonly name:        string;
    readonly description: string;
    readonly details:     string;
}

const helpSections: Array<IHelpSection> =
[
    { view: "search",      name: "Search Help",                 description: "Search documentation and guides" },
    { view: "chat",        name: "Chat With Virtual Assistant", description: "Get AI-powered assistance" },
    { view: "feedback",    name: "Provide Feedback",            description: "Report issues or suggestions" },
    { view: "survey",      name: "Take Survey",                 description: "Share your experience with Granite" },
    { view: "diagnostics", name: "View Diagnostics",            description: "System health and connectivity" },
    { view: "about",       name: "About Granite",               description: "Version and application information" },
];

export const HELP_SUB_VIEW: string = "help";

export const HELP_VIEWS: ReadonlyArray<HelpViewName> = helpSections.map(section => section.view);

const diagnosticChecks: Array<IDiagnosticCheck> =
[
    { status: "passed",    name: "Database Connectivity",  description: "Primary database cluster",       details: "Connected. Replication lag within SLA." },
    { status: "passed",    name: "Gateway Service",        description: "Granite.Gateway",             details: "Routing to all backend services normally." },
    { status: "passed",    name: "FrontEndController",     description: "Granite.FrontEndController",  details: "User and admin hosts responding within SLA." },
    { status: "recovered", name: "Outbox Event Relay",     description: "Granite.Outbox",              details: "Transient Kafka connection error at startup; recovered after one retry." },
    { status: "passed",    name: "Authentication Service", description: "SSO and token validation",       details: "Token validation latency within SLA." },
    { status: "failed",    name: "External Integration",   description: "Downstream partner connection",  details: "Connection timed out. Replace with your real integration checks." },
];

function DiagnosticStatusRenderer(props: { value: string }): ReactElement
{
    if (props.value === "passed")
    {
        return (
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#2b8a3e"
                 strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <circle cx="12" cy="12" r="10" />
                <polyline points="9 12 12 15 16 9" />
            </svg>
        );
    }

    if (props.value === "recovered")
    {
        return (
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#e67700"
                 strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" />
                <line x1="12" y1="9" x2="12" y2="13" />
                <line x1="12" y1="17" x2="12.01" y2="17" />
            </svg>
        );
    }

    return (
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#fa5252"
             strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <circle cx="12" cy="12" r="10" />
            <line x1="15" y1="9" x2="9" y2="15" />
            <line x1="9" y1="9" x2="15" y2="15" />
        </svg>
    );
}

const diagnosticColumnDefs: Array<ColDef> =
[
    { field: "status",      headerName: "Status",      width: 90,  cellRenderer: DiagnosticStatusRenderer, headerClass: "ag-header-center", cellStyle: { display: "flex", justifyContent: "center", paddingTop: 8 } },
    { field: "name",        headerName: "Name",        width: 220                                         },
    { field: "description", headerName: "Description", width: 260                                         },
    { field: "details",     headerName: "Details",     flex: 1, wrapText: true, autoHeight: true          },
];



export function HelpView(): ReactElement
{
    const [selected, select]                  = useSubView<HelpViewName>(HELP_SUB_VIEW,HELP_VIEWS,"search");
    const [opened, { toggle }]                = useDisclosure(true);




    const colorScheme = useComputedColorScheme("light");
    const isDark      = colorScheme === "dark";

    const sidebarBg = isDark ? "#3a3a3a" : "#e8e8e8";
    const viewBg    = isDark ? "#3e3e3e" : "#ffffff";
    const iconColor = isDark ? "#c1c2c5" : "#495057";


    function handleTabChange(v: string | null): void
    {
        const section: IHelpSection | undefined = helpSections.find(s => s.view === v);

        if (section)
            select(section.view);
    }

    function renderDiagnostics(): ReactElement
    {
        return (
            <Stack gap="md" p="md" style={{ flex: 1, minWidth: 0, minHeight: 0, background: viewBg }}>
                <Title order={3} style={{ flexShrink: 0 }}>Diagnostic Checks</Title>
                <div className="ag-theme-quartz" style={{ flex: 1, minHeight: 0, width: "100%" }}>
                    <AgGridReact
                        theme={gridTheme}
                        rowData={diagnosticChecks}
                        columnDefs={diagnosticColumnDefs}
                        defaultColDef={{ sortable: true, resizable: true }}
                    />
                </div>
            </Stack>
        );
    }

    function renderAbout(): ReactElement
    {
        return (
            <Stack gap="lg" p="md" style={{ flex: 1, minWidth: 0, minHeight: 0, background: viewBg, overflowY: "auto" }}>
                <div>
                    <Title order={3}>Granite</Title>
                    <Text size="sm" mt="sm">
                        Granite is a template application generated from the Granite system template.
                        Replace this description with a short summary of what your system does, who uses it,
                        and the integrations and architectural patterns it depends on.
                    </Text>
                </div>

                <div>
                    <Title order={3}>Version</Title>
                    <Text size="sm" mt="sm">1.0.0-SNAPSHOT</Text>
                </div>

                <div>
                    <Title order={3}>Colophon</Title>
                    <Text size="sm" mt="sm" fs="italic">On the name Granite</Text>
                    <Text size="sm" mt="sm">
                        Replace this with the story behind your system's name. Describe why it was chosen,
                        what it represents, and any history or meaning that connects the name to the work
                        the system does.
                    </Text>
                </div>
            </Stack>
        );
    }

    return (
        <Stack gap={0} className="view-container">
            <Group
                gap="sm"
                px="sm"
                py={6}
                className="view-toolbar"
            >
                <ActionIcon variant="subtle" size="lg" onClick={toggle}>
                    <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24"
                         fill="none" stroke={iconColor} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                        <line x1="3" y1="6" x2="21" y2="6" />
                        <line x1="3" y1="12" x2="21" y2="12" />
                        <line x1="3" y1="18" x2="21" y2="18" />
                    </svg>
                </ActionIcon>
            </Group>

            <Group align="stretch" gap={0} wrap="nowrap" style={{ flex: 1, minHeight: 0 }}>
                <nav style={{
                    width:      opened ? 280 : 0,
                    overflow:   "hidden",
                    transition: "width 200ms ease",
                    flexShrink: 0,
                    background: sidebarBg,
                }}>
                    <div style={{ width: 280 }}>
                        <Tabs
                            orientation="vertical"
                            variant="unstyled"
                            value={selected}
                            onChange={handleTabChange}
                            styles={{ list: { width: "100%" } }}
                        >
                            <Tabs.List>
                                {helpSections.map(s =>
                                {
                                    const isActive = s.view === selected;

                                    return (
                                        <Tabs.Tab
                                            key={s.view}
                                            value={s.view}
                                            py="md"
                                            px="lg"
                                            style={{
                                                width:       "100%",
                                                borderLeft:  "4px solid " + (isActive ? "#5d8abf" : "transparent"),
                                                background:  isActive ? "rgba(93, 138, 191, 0.1)" : "transparent",
                                                textAlign:   "left",
                                                transition:  "background 0.15s, border-color 0.15s",
                                            }}
                                        >
                                            <Text size="sm" fw={isActive ? 600 : 400}
                                                  c={isActive ? "#5d8abf" : undefined}>{s.name}</Text>
                                        </Tabs.Tab>
                                    );
                                })}
                            </Tabs.List>
                        </Tabs>
                    </div>
                </nav>

                {selected === "search"      && <ContentSearchView style={{ background: viewBg }} />}
                {selected === "chat"        && <AgentChatView style={{ background: viewBg }} />}
                {selected === "feedback"    && <FeedbackView style={{ background: viewBg }} />}
                {selected === "survey"      && <SurveyView style={{ background: viewBg }} onDismiss={() => select("search")} />}
                {selected === "diagnostics" && renderDiagnostics()}
                {selected === "about"       && renderAbout()}
            </Group>
        </Stack>
    );
}

//////////////////////////////////////////////////////////////////////////////
