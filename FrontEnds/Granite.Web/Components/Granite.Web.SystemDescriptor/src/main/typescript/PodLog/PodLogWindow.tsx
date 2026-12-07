//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptor
//////////////////////////////////////////////////////////////////////////////

import { useEffect, useLayoutEffect, useMemo, useRef, useState } from "react";
import type { PointerEvent as ReactPointerEvent, ReactElement }  from "react";
import { ActionIcon, Alert, Button, Group, Paper, Select, Slider,
         Switch, Text, TextInput, Tooltip }                      from "@mantine/core";
import { GraniteFrontEndControllerServiceClient }                from "granite.frontendcontroller.client/RequestReply";
import type { IGraniteFrontEndControllerServiceClient }          from "granite.frontendcontroller.client/RequestReply";
import { HandleInputRequestBuilder }                             from "strata.frontendcontroller.service/RequestReply";
import type { HandleSystemInputReply, SystemInput }              from "granite.frontendcontroller.service/RequestReply";
import { useAuthentication }                                     from "granite.web.authentication/Authentication";
import { DEFAULT_ROWS, MAX_ROWS, MIN_ROWS, clampRows, findMatches, formatLogTime,
         mergeLines, nextMatch, segmentsOf }                     from "./PodLog";
import type { ILogLine, ILogMatch }                              from "./PodLog";

const SOURCE:        string = "Home.System";
const COMMAND:       string = "TailPodLog";
const DESTINATION:   string = "PodLogView";
const POLL_MS:       number = 2000;
const LINE_HEIGHT:   number = 18;
const MIN_WIDTH:     number = 520;
const DEFAULT_WIDTH: number = 880;

export interface IPodLogWindowProps
{
    readonly service:    string;
    readonly pod:        string;
    readonly owner:      string;
    readonly logHistory: number;
    readonly zIndex:     number;
    readonly offset:     number;
    readonly onFocus:    () => void;
    readonly onClose:    () => void;
}

export function PodLogWindow(props: IPodLogWindowProps): ReactElement
{
    const { createFrontEndClient }        = useAuthentication();
    const [lines, setLines]               = useState<Array<ILogLine>>([]);
    const [containers, setContainers]     = useState<Array<string>>([]);
    const [container, setContainer]       = useState<string | null>(null);
    const [restarts, setRestarts]         = useState<number>(0);
    const [previous, setPrevious]         = useState<boolean>(false);
    const [rows, setRows]                 = useState<number>(DEFAULT_ROWS);
    const [query, setQuery]               = useState<string>("");
    const [current, setCurrent]           = useState<number>(-1);
    const [following, setFollowing]       = useState<boolean>(true);
    const [error, setError]               = useState<string | null>(null);
    const [position, setPosition]         = useState<{ x: number; y: number }>(
        { x: 120 + props.offset * 32, y: 120 + props.offset * 32 });
    const [width, setWidth]               = useState<number>(DEFAULT_WIDTH);
    const box                             = useRef<HTMLDivElement | null>(null);
    const since                           = useRef<string | null>(null);
    const inFlight                        = useRef<boolean>(false);
    const historyRef                      = useRef<number>(props.logHistory);

    historyRef.current = props.logHistory;

    useEffect(() =>
    {
        let   active: boolean                                 = true;
        const client: IGraniteFrontEndControllerServiceClient =
            createFrontEndClient((url,fetchFunction) => new GraniteFrontEndControllerServiceClient(url,fetchFunction),props.service);

        since.current    = null;
        inFlight.current = false;
        setLines([]);
        setError(null);
        setCurrent(-1);

        const poll = (): void =>
        {
            if (!active || inFlight.current || (since.current !== null && document.visibilityState !== "visible"))
            {
                return;
            }

            const input: SystemInput =
                {
                    userId:      null,
                    source:      SOURCE,
                    command:     COMMAND,
                    destination: DESTINATION,
                    pod:         props.pod,
                    container:   container,
                    previous:    previous,
                    sinceTime:   since.current,
                    tailLines:   historyRef.current,
                } as SystemInput;
            const fail = (message: string): void =>
            {
                inFlight.current = false;

                if (active)
                    setError(message);
            };

            inFlight.current = true;
            client
                .handleSystemInput(HandleInputRequestBuilder.newBuilder<SystemInput>().setInput(input).build())
                .thenApply((reply: HandleSystemInputReply) =>
                {
                    inFlight.current = false;

                    if (!active)
                        return reply;

                    const log      = reply.output?.podLog;
                    const failures = reply.output?.failureMessages ?? [];

                    if (reply.success === false || log == null)
                    {
                        setError(reply.failureMessage ?? failures[0] ?? "Unable to tail the pod log");
                        return reply;
                    }

                    setError(null);
                    setContainers(log.containers ?? []);
                    setRestarts(log.restarts ?? 0);

                    if (container === null && log.container)
                        setContainer(log.container);

                    since.current = log.lastTimestamp ?? since.current;
                    setLines(existing => mergeLines(existing,log.lines,historyRef.current));
                    return reply;
                })
                .exceptionally((e: Error) =>
                {
                    fail(e?.message ?? "Unable to tail the pod log");
                    return {} as HandleSystemInputReply;
                })
                .subscribe(undefined,(e: Error) => fail(e?.message ?? "Unable to tail the pod log"));
        };

        poll();

        const timer = window.setInterval(poll,POLL_MS);

        return () =>
        {
            active = false;
            window.clearInterval(timer);
            client.close();
        };
    }, [props.pod,container,previous]);

    useEffect(() =>
    {
        setLines(existing => existing.length > props.logHistory ? existing.slice(existing.length - props.logHistory) : existing);
    }, [props.logHistory]);

    const matches: Array<ILogMatch> = useMemo(() => findMatches(lines,query), [lines,query]);

    const byLine: Map<number,{ first: number; items: Array<ILogMatch> }> = useMemo(() =>
    {
        const map = new Map<number,{ first: number; items: Array<ILogMatch> }>();

        matches.forEach((match,index) =>
        {
            const entry = map.get(match.line);

            if (entry == null)
                map.set(match.line,{ first: index, items: [match] });
            else
                entry.items.push(match);
        });

        return map;
    }, [matches]);

    useLayoutEffect(() =>
    {
        if (following && box.current != null)
        {
            box.current.scrollTop = box.current.scrollHeight;
        }
    }, [lines,following,rows]);

    useEffect(() =>
    {
        if (current < 0 || current >= matches.length || box.current == null)
        {
            return;
        }

        const element = box.current.querySelector<HTMLElement>("[data-line='" + matches[current].line + "']");

        if (element != null)
        {
            box.current.scrollTop = element.offsetTop - box.current.clientHeight / 2;
        }
    }, [current,query]);

    const handleScroll = (): void =>
    {
        const element = box.current;

        if (element == null)
        {
            return;
        }

        const atBottom: boolean = element.scrollTop + element.clientHeight >= element.scrollHeight - 4;

        if (following && !atBottom)
            setFollowing(false);
        else if (!following && atBottom && query.trim() === "")
            setFollowing(true);
    };

    const handleQuery = (value: string): void =>
    {
        setQuery(value);

        if (value.trim() !== "")
        {
            setFollowing(false);
            setCurrent(0);
        }
        else
        {
            setCurrent(-1);
        }
    };

    const jump = (direction: 1 | -1): void =>
    {
        setFollowing(false);
        setCurrent(value => nextMatch(value,matches.length,direction));
    };

    const startDrag = (event: ReactPointerEvent<HTMLDivElement>): void =>
    {
        if ((event.target as HTMLElement).closest("button") != null)
        {
            return;
        }

        const startX: number = event.clientX - position.x;
        const startY: number = event.clientY - position.y;
        const move = (e: PointerEvent): void =>
            setPosition({ x: Math.max(0,e.clientX - startX), y: Math.max(0,e.clientY - startY) });
        const stop = (): void =>
        {
            window.removeEventListener("pointermove",move);
            window.removeEventListener("pointerup",stop);
        };

        props.onFocus();
        window.addEventListener("pointermove",move);
        window.addEventListener("pointerup",stop);
    };

    const startResize = (event: ReactPointerEvent<HTMLDivElement>): void =>
    {
        event.preventDefault();

        const startX:     number = event.clientX;
        const startY:     number = event.clientY;
        const startWidth: number = width;
        const startRows:  number = rows;
        const move = (e: PointerEvent): void =>
        {
            setWidth(Math.max(MIN_WIDTH,startWidth + e.clientX - startX));
            setRows(clampRows(startRows + (e.clientY - startY) / LINE_HEIGHT));
        };
        const stop = (): void =>
        {
            window.removeEventListener("pointermove",move);
            window.removeEventListener("pointerup",stop);
        };

        window.addEventListener("pointermove",move);
        window.addEventListener("pointerup",stop);
    };

    const renderLine = (line: ILogLine, index: number): ReactElement =>
    {
        const entry = byLine.get(index);

        return (
            <div key={line.key} data-line={index}
                 style={{ whiteSpace: "pre", padding: "0 10px", lineHeight: LINE_HEIGHT + "px",
                          background: entry != null && current >= entry.first && current < entry.first + entry.items.length
                              ? "rgba(93, 138, 191, 0.18)" : undefined }}>
                <span style={{ color: "#7f8c99" }}>{formatLogTime(line.timestamp)}</span>
                {line.timestamp != null ? "  " : ""}
                {entry == null
                    ? line.text
                    : segmentsOf(line.text,entry.items,entry.first).map((segment,i) =>
                        segment.match == null
                            ? <span key={i}>{segment.text}</span>
                            : <mark key={i} style={{ background: segment.match === current ? "#ff922b" : "#e8b339",
                                                     color: "#111", borderRadius: 2 }}>{segment.text}</mark>)}
            </div>
        );
    };

    return (
        <Paper shadow="xl" withBorder radius="md" onPointerDown={props.onFocus}
               style={{ position: "fixed", left: position.x, top: position.y, width: width, zIndex: props.zIndex,
                        display: "flex", flexDirection: "column", overflow: "hidden" }}>
            <Group gap="xs" px="sm" py={6} wrap="nowrap" onPointerDown={startDrag}
                   style={{ cursor: "move", userSelect: "none", background: "var(--mantine-color-default-hover)",
                            borderBottom: "1px solid var(--mantine-color-default-border)" }}>
                <Text fw={600} size="sm">{props.owner}</Text>
                <Text size="sm" c="dimmed">—</Text>
                <Text size="sm" c="dimmed" ff="monospace" truncate="end" style={{ flex: 1, minWidth: 0 }}>{props.pod}</Text>
                <ActionIcon variant="subtle" aria-label="Close" onClick={props.onClose}>✕</ActionIcon>
            </Group>
            <Group gap="md" px="sm" py={6} wrap="wrap"
                   style={{ borderBottom: "1px solid var(--mantine-color-default-border)" }}>
                <Group gap={6} wrap="nowrap">
                    <Text size="xs" c="dimmed">Rows</Text>
                    <Slider min={MIN_ROWS} max={MAX_ROWS} value={rows} onChange={setRows} w={150} size="sm"
                            label={null} aria-label="Visible rows" />
                    <Text size="xs" fw={600} w={28}>{rows}</Text>
                </Group>
                {containers.length > 1 && (
                    <Select size="xs" w={190} aria-label="Container" data={containers} value={container}
                            allowDeselect={false} onChange={value => setContainer(value)} />
                )}
                {restarts > 0 && (
                    <Switch size="xs" label="Previous (before restart)" checked={previous}
                            onChange={event => setPrevious(event.currentTarget.checked)} />
                )}
                <Group gap={4} wrap="nowrap">
                    <TextInput size="xs" w={200} placeholder="Search log" value={query} aria-label="Search log"
                               onChange={event => handleQuery(event.currentTarget.value)}
                               onKeyDown={event =>
                               {
                                   if (event.key === "Enter")
                                   {
                                       event.preventDefault();
                                       jump(event.shiftKey ? -1 : 1);
                                   }
                               }} />
                    <Text size="xs" c="dimmed" w={70}>
                        {query.trim() === "" ? "" : matches.length === 0 ? "no matches" : (current + 1) + " of " + matches.length}
                    </Text>
                    <Tooltip label="Previous match (Shift+Enter)">
                        <ActionIcon size="sm" variant="default" aria-label="Previous match" disabled={matches.length === 0}
                                    onClick={() => jump(-1)}>↑</ActionIcon>
                    </Tooltip>
                    <Tooltip label="Next match (Enter)">
                        <ActionIcon size="sm" variant="default" aria-label="Next match" disabled={matches.length === 0}
                                    onClick={() => jump(1)}>↓</ActionIcon>
                    </Tooltip>
                </Group>
                <Button size="compact-xs" variant={following ? "subtle" : "light"} color={following ? "green" : "blue"}
                        ml="auto" onClick={() => { setFollowing(true); setCurrent(-1); }}>
                    {following ? "● Following" : "⤓ Follow"}
                </Button>
            </Group>
            {error != null && <Alert color="red" py={4} radius={0}>{error}</Alert>}
            <div ref={box} onScroll={handleScroll}
                 style={{ height: rows * LINE_HEIGHT + 8, overflow: "auto", padding: "4px 0",
                          fontFamily: "ui-monospace, Consolas, monospace", fontSize: 12,
                          background: "var(--mantine-color-body)" }}>
                {lines.map(renderLine)}
            </div>
            <Group justify="space-between" px="sm" py={2}
                   style={{ borderTop: "1px solid var(--mantine-color-default-border)", position: "relative" }}>
                <Text size="xs" c="dimmed">{lines.length} lines kept{container ? " · " + container : ""}{previous ? " · previous run" : ""}</Text>
                <Text size="xs" c="dimmed" pr="md">history {props.logHistory} lines · polling every {POLL_MS / 1000} s</Text>
                <div onPointerDown={startResize} aria-label="Resize"
                     style={{ position: "absolute", right: 0, bottom: 0, width: 16, height: 16, cursor: "nwse-resize",
                              background: "linear-gradient(135deg, transparent 50%, #888 50%, #888 60%, transparent 60%,"
                                        + " transparent 70%, #888 70%, #888 80%, transparent 80%)" }} />
            </Group>
        </Paper>
    );
}

//////////////////////////////////////////////////////////////////////////////
