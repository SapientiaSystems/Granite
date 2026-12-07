//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptor
//////////////////////////////////////////////////////////////////////////////

import { useEffect, useMemo, useRef, useState }        from "react";
import type { CSSProperties, ReactElement }             from "react";
import { ActionIcon, Alert, Group, Menu, Stack, Text, Title,
         Tooltip }                                      from "@mantine/core";
import { GraniteFrontEndControllerServiceClient }       from "granite.frontendcontroller.client/RequestReply";
import type { IGraniteFrontEndControllerServiceClient } from "granite.frontendcontroller.client/RequestReply";
import { GetOutputRequestBuilder,
         HandleInputRequestBuilder }                    from "strata.frontendcontroller.service/RequestReply";
import type { GetSystemOutputReply, HandleSystemInputReply,
              SystemInput, SystemOutput }               from "granite.frontendcontroller.service/RequestReply";
import { useAuthentication }                            from "granite.web.authentication/Authentication";
import { SystemGrid, buildSystemRows, isPodRow, stateColor,
         stateLabel, stateOf }                          from "../View";
import type { ISystemRow }                              from "../View";
import { PodLogWindow, podLogSettingsOf }               from "../PodLog";
import type { IPodLogSettings, PodLogSettingsInput }    from "../PodLog";

const SOURCE:          string = "Home.System";
const DESTINATION:     string = "SystemView";
const SERVICE:         string = "frontendcontroller-user-service";
const REFRESH_SECONDS: number = 15;

const svgProps = { xmlns: "http://www.w3.org/2000/svg", width: 20, height: 20, viewBox: "0 0 24 24",
                   fill: "none", stroke: "currentColor", strokeWidth: 2,
                   strokeLinecap: "round" as const, strokeLinejoin: "round" as const };

const refreshIcon:    ReactElement = (<><polyline points="23 4 23 10 17 10" /><polyline points="1 20 1 14 7 14" />
                                        <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15" /></>);
const rediscoverIcon: ReactElement = (<><circle cx="11" cy="11" r="7" /><line x1="21" y1="21" x2="16.65" y2="16.65" /></>);
const tailIcon:       ReactElement = (<><rect x="3" y="4" width="18" height="16" rx="2" /><line x1="7" y1="9" x2="17" y2="9" />
                                        <line x1="7" y1="13" x2="17" y2="13" /><line x1="7" y1="17" x2="13" y2="17" /></>);

interface ILogWindow
{
    readonly pod:    string;
    readonly owner:  string;
    readonly z:      number;
    readonly offset: number;
}

export interface ISystemViewProps
{
    readonly service?:        string;
    readonly refreshSeconds?:      number;
    readonly logSettings?:         PodLogSettingsInput;
    readonly onLogSettingsChange?: (change: Partial<IPodLogSettings>) => void;
    readonly className?:           string;
    readonly style?:          CSSProperties;
}

function toolbarButton(label: string, text: string, icon: ReactElement, onClick: () => void,
                       disabled: boolean): ReactElement
{
    return (
        <Tooltip label={label}>
            <Stack align="center" gap={2}>
                <ActionIcon variant="default" size="lg" aria-label={text} onClick={onClick} disabled={disabled}>
                    <svg {...svgProps}>{icon}</svg>
                </ActionIcon>
                <Text size="xs" c={disabled ? "dimmed" : undefined}>{text}</Text>
            </Stack>
        </Tooltip>
    );
}

function formatTime(value: string | null | undefined): string
{
    if (value == null || value === "")
    {
        return "";
    }

    const time: Date = new Date(value);

    return Number.isNaN(time.getTime()) ? value : time.toLocaleTimeString();
}

export function SystemView(props: ISystemViewProps): ReactElement
{
    const service:  string                = props.service ?? SERVICE;
    const interval: number                = props.refreshSeconds ?? REFRESH_SECONDS;
    const { state, createFrontEndClient } = useAuthentication();
    const [output, setOutput]             = useState<SystemOutput | null>(null);
    const [loading, setLoading]           = useState<boolean>(true);
    const [busy, setBusy]                 = useState<boolean>(false);
    const [messages, setMessages]         = useState<Array<string>>([]);
    const [reload, setReload]             = useState<number>(0);
    const signedIn: boolean               = state.status === "authenticated" || state.status === "reauthenticating";
    const first                           = useRef<boolean>(true);
    const [selected, setSelected]         = useState<ISystemRow | null>(null);
    const [windows, setWindows]           = useState<Array<ILogWindow>>([]);
    const nextZ                           = useRef<number>(300);
    const nextOffset                      = useRef<number>(0);
    const [menu, setMenu]                 = useState<{ row: ISystemRow; x: number; y: number } | null>(null);
    const logSettings: IPodLogSettings    = podLogSettingsOf(props.logSettings);

    const createClient = (): IGraniteFrontEndControllerServiceClient =>
        createFrontEndClient((url,fetchFunction) => new GraniteFrontEndControllerServiceClient(url,fetchFunction),service);

    const apply = (data: SystemOutput | undefined): void =>
    {
        setOutput(data ?? null);
        setMessages(data?.failureMessages ?? []);
    };

    useEffect(() =>
    {
        if (!signedIn)
        {
            setOutput(null);
            setLoading(state.status === "restoring");
            return;
        }

        const client: IGraniteFrontEndControllerServiceClient = createClient();
        const fail = (error: unknown): void =>
        {
            setMessages([(error as Error)?.message ?? "Failed to check the system"]);
            setLoading(false);
        };

        setLoading(first.current);
        client
            .getSystemOutput(GetOutputRequestBuilder.newBuilder().setSource(SOURCE).setDestination(DESTINATION).build())
            .thenApply((reply: GetSystemOutputReply) =>
            {
                if (reply.success === false)
                    setMessages([reply.failureMessage ?? "Failed to check the system"]);
                else
                    apply(reply.output);

                first.current = false;
                setLoading(false);
                return reply;
            })
            .exceptionally((error: Error) =>
            {
                fail(error);
                return {} as GetSystemOutputReply;
            })
            .subscribe(undefined,fail);

        return () => { client.close(); };
    }, [reload,signedIn,state.status]);

    useEffect(() =>
    {
        if (!signedIn || interval <= 0)
        {
            return;
        }

        const timer = window.setInterval(() =>
        {
            if (document.visibilityState === "visible")
                setReload(previous => previous + 1);
        }, interval * 1000);

        return () => { window.clearInterval(timer); };
    }, [signedIn,interval]);

    const rediscover = (): void =>
    {
        const client: IGraniteFrontEndControllerServiceClient = createClient();
        const input:  SystemInput                             =
            { userId: null, source: SOURCE, command: "Rediscover", destination: DESTINATION } as SystemInput;
        const done = (): void => { client.close(); setBusy(false); };

        setBusy(true);
        client
            .handleSystemInput(HandleInputRequestBuilder.newBuilder<SystemInput>().setInput(input).build())
            .thenApply((reply: HandleSystemInputReply) =>
            {
                if (reply.success === false)
                    setMessages([reply.failureMessage ?? "Failed to rediscover the system"]);
                else
                    apply(reply.output);

                done();
                return reply;
            })
            .exceptionally((error: Error) =>
            {
                setMessages([error?.message ?? "Failed to rediscover the system"]);
                done();
                return {} as HandleSystemInputReply;
            })
            .subscribe(undefined,(error: Error) =>
            {
                setMessages([error?.message ?? "Failed to rediscover the system"]);
                done();
            });
    };

    const focusWindow = (pod: string): void =>
    {
        const z: number = ++nextZ.current;

        setWindows(list => list.map(w => w.pod === pod ? { ...w, z: z } : w));
    };

    const tailPodLog = (row: ISystemRow | null = selected): void =>
    {
        if (!isPodRow(row))
        {
            return;
        }

        const pod:   string = row!.pod!;
        const owner: string = row!.owner ?? "";

        if (windows.some(w => w.pod === pod))
        {
            focusWindow(pod);
            return;
        }

        const offset: number = nextOffset.current;

        nextOffset.current = (offset + 1) % 6;
        setWindows(list => [...list,{ pod: pod, owner: owner, z: ++nextZ.current, offset: offset }]);
    };

    const rows       = useMemo(() => buildSystemRows(output?.descriptor,output?.status), [output]);
    const status     = output?.status;
    const descriptor = output?.descriptor;
    const overall    = stateOf(status?.state);
    const appeared:    Array<string> = status?.appeared ?? [];
    const disappeared: Array<string> = status?.disappeared ?? [];

    return (
        <Stack gap="md" p="md" className={props.className}
               style={{ flex: 1, minWidth: 0, minHeight: 0, ...props.style }}>
            <Group gap="xl" justify="flex-start" wrap="wrap" style={{ alignItems: "center", flexShrink: 0 }}>
                <Stack gap={4}>
                    <Group gap={8} wrap="nowrap">
                        <span style={{ width: 12, height: 12, borderRadius: 6, background: stateColor(overall), display: "inline-block" }} />
                        <Title order={3}>System {stateLabel(overall).toLowerCase()}</Title>
                        {descriptor?.systemKey && <Text size="sm" c="dimmed">{descriptor.systemKey}</Text>}
                    </Group>
                    <Text size="xs" c="dimmed">
                        {status?.checked ? "as of " + formatTime(status.checked) : ""}
                        {interval > 0 ? " · refreshes every " + interval + " s" : ""}
                        {descriptor?.version != null ? " · snapshot v" + descriptor.version : ""}
                        {descriptor?.discovered ? " · discovered " + formatTime(descriptor.discovered) : ""}
                    </Text>
                </Stack>
                <Group gap="sm" wrap="nowrap">
                    {output?.canTailPodLogs === true &&
                        toolbarButton(isPodRow(selected) ? "Tail the log of " + selected!.pod : "Select a pod row to tail its log",
                                      "Tail Pod Log",tailIcon,() => tailPodLog(),!isPodRow(selected) || !signedIn)}
                    {toolbarButton("Refresh System Status","Refresh",refreshIcon,() => setReload(previous => previous + 1),loading || busy || !signedIn)}
                    {output?.canRediscover === true &&
                        toolbarButton("Rediscover the system and store a new snapshot","Rediscover",rediscoverIcon,rediscover,busy || !signedIn)}
                </Group>
            </Group>
            {messages.length > 0 && (
                <Alert color="red" withCloseButton onClose={() => setMessages([])}>
                    {messages.map((m,i) => <div key={i}>{m}</div>)}
                </Alert>
            )}
            {status != null && !status.kubernetesAvailable && (
                <Alert color="yellow">Kubernetes is unavailable: only the configured databases are checked.</Alert>
            )}
            {(appeared.length > 0 || disappeared.length > 0) && (
                <Alert color="blue">
                    {appeared.length > 0 && <div>Not in the snapshot: {appeared.join(", ")}</div>}
                    {disappeared.length > 0 && <div>Missing since the snapshot: {disappeared.join(", ")}</div>}
                </Alert>
            )}
            {!signedIn && state.status !== "restoring" && (
                <Text size="sm">Log in to see the system.</Text>
            )}
            <div style={{ flex: 1, minHeight: 360, display: "flex", flexDirection: "column" }}>
                <SystemGrid rows={output == null ? [] : rows} loading={loading || busy} onSelectedRowChange={setSelected}
                            onRowContextMenu={output?.canTailPodLogs === true && signedIn
                                ? (row,x,y) => setMenu({ row: row, x: x, y: y }) : undefined} />
            </div>
            {windows.map(w => (
                <PodLogWindow key={w.pod} service={service} pod={w.pod} owner={w.owner} settings={logSettings}
                              onSettingsChange={props.onLogSettingsChange}
                              zIndex={w.z} offset={w.offset} onFocus={() => focusWindow(w.pod)}
                              onClose={() => setWindows(list => list.filter(o => o.pod !== w.pod))} />
            ))}
            {menu != null && (
                <Menu opened onChange={opened => { if (!opened) setMenu(null); }} position="bottom-start" shadow="md">
                    <Menu.Target>
                        <div style={{ position: "fixed", left: menu.x, top: menu.y, width: 1, height: 1 }} />
                    </Menu.Target>
                    <Menu.Dropdown>
                        <Menu.Label>{menu.row.pod}</Menu.Label>
                        <Menu.Item leftSection={<svg {...svgProps} width={16} height={16}>{tailIcon}</svg>}
                                   onClick={() => { tailPodLog(menu.row); setMenu(null); }}>
                            Tail Pod Log
                        </Menu.Item>
                    </Menu.Dropdown>
                </Menu>
            )}
        </Stack>
    );
}

//////////////////////////////////////////////////////////////////////////////
