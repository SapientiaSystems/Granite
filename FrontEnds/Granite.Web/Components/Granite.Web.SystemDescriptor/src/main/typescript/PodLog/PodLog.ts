//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptor
//////////////////////////////////////////////////////////////////////////////

import type { PodLogLineData } from "granite.systemdescriptor.service/RequestReply";

export const MIN_ROWS:            number = 10;
export const MAX_ROWS:            number = 100;
export const DEFAULT_ROWS:        number = 30;
export const DEFAULT_LOG_HISTORY: number = 5000;
export const MIN_LOG_HISTORY:     number = 100;
export const MAX_LOG_HISTORY:     number = 10000;
export const DEFAULT_REFRESH:     number = 15;
export const DEFAULT_WIDTH:       number = 880;
export const DEFAULT_POLL:        number = 2;

export const SYSTEM_PREFERENCES =
{
    refreshSeconds: { key: "granite.systemRefreshSeconds", min: 0,               max: 300,             fallback: DEFAULT_REFRESH },
    history:        { key: "granite.systemLogHistory",     min: MIN_LOG_HISTORY, max: MAX_LOG_HISTORY, fallback: DEFAULT_LOG_HISTORY },
    rowsMin:        { key: "granite.systemLogRowsMin",     min: 5,               max: 100,             fallback: MIN_ROWS },
    rowsMax:        { key: "granite.systemLogRowsMax",     min: 10,              max: 500,             fallback: MAX_ROWS },
    rows:           { key: "granite.systemLogRows",        min: 5,               max: 500,             fallback: DEFAULT_ROWS },
    width:          { key: "granite.systemLogWidth",       min: 520,             max: 4000,            fallback: DEFAULT_WIDTH },
    pollSeconds:    { key: "granite.systemLogPollSeconds", min: 1,               max: 30,              fallback: DEFAULT_POLL },
} as const;

export interface IPodLogSettings
{
    readonly history:     number;
    readonly rowsMin:     number;
    readonly rowsMax:     number;
    readonly rows:        number;
    readonly width:       number;
    readonly pollSeconds: number;
}

export type PodLogSettingsInput = { readonly [K in keyof IPodLogSettings]?: unknown };

export const DEFAULT_POD_LOG_SETTINGS: IPodLogSettings =
{
    history:     DEFAULT_LOG_HISTORY,
    rowsMin:     MIN_ROWS,
    rowsMax:     MAX_ROWS,
    rows:        DEFAULT_ROWS,
    width:       DEFAULT_WIDTH,
    pollSeconds: DEFAULT_POLL,
};

export function numberIn(value: unknown, min: number, max: number, fallback: number): number
{
    const n: number = typeof value === "number" ? value : value == null || value === "" ? NaN : Number(value);

    return Number.isFinite(n) ? Math.min(max,Math.max(min,Math.round(n))) : fallback;
}

export function refreshSecondsOf(value: unknown): number
{
    const p = SYSTEM_PREFERENCES.refreshSeconds;

    return numberIn(value,p.min,p.max,p.fallback);
}

export function podLogSettingsOf(input: PodLogSettingsInput | null | undefined): IPodLogSettings
{
    const p     = SYSTEM_PREFERENCES;
    const value = input ?? {};
    const a     = numberIn(value.rowsMin,p.rowsMin.min,p.rowsMin.max,p.rowsMin.fallback);
    const b     = numberIn(value.rowsMax,p.rowsMax.min,p.rowsMax.max,p.rowsMax.fallback);
    const min   = Math.min(a,b);
    const max   = Math.max(a,b);

    return {
        history:     numberIn(value.history,p.history.min,p.history.max,p.history.fallback),
        rowsMin:     min,
        rowsMax:     max,
        rows:        clampRows(numberIn(value.rows,p.rows.min,p.rows.max,p.rows.fallback),min,max),
        width:       numberIn(value.width,p.width.min,p.width.max,p.width.fallback),
        pollSeconds: numberIn(value.pollSeconds,p.pollSeconds.min,p.pollSeconds.max,p.pollSeconds.fallback),
    };
}

export interface ILogLine
{
    readonly key:       number;
    readonly timestamp: string | null;
    readonly text:      string;
}

export interface ILogMatch
{
    readonly line:   number;
    readonly start:  number;
    readonly length: number;
}

export interface ILogSegment
{
    readonly text:  string;
    readonly match: number | null;
}

export function logHistoryOf(value: unknown): number
{
    return numberIn(value,MIN_LOG_HISTORY,MAX_LOG_HISTORY,DEFAULT_LOG_HISTORY);
}

export function clampRows(value: number, min: number = MIN_ROWS, max: number = MAX_ROWS): number
{
    return Math.min(max,Math.max(min,Math.round(value)));
}

export function mergeLines(existing: Array<ILogLine>, incoming: Array<PodLogLineData> | undefined,
                           history: number): Array<ILogLine>
{
    if (incoming == null || incoming.length === 0)
    {
        return existing.length > history ? existing.slice(existing.length - history) : existing;
    }

    let key: number = existing.length > 0 ? existing[existing.length - 1].key + 1 : 0;

    const added: Array<ILogLine> = incoming.map((line): ILogLine => ({
        key:       key++,
        timestamp: line.timestamp ?? null,
        text:      line.text ?? "",
    }));

    return trimTo([...existing,...added],history);
}

export function trimTo(lines: Array<ILogLine>, history: number): Array<ILogLine>
{
    return lines.length > history ? lines.slice(lines.length - history) : lines;
}

export function findMatches(lines: Array<ILogLine>, query: string): Array<ILogMatch>
{
    const needle: string = query.trim().toLowerCase();

    if (needle.length === 0)
    {
        return [];
    }

    const matches: Array<ILogMatch> = [];

    lines.forEach((line,index) =>
    {
        const haystack: string = line.text.toLowerCase();
        let   from:     number = haystack.indexOf(needle);

        while (from >= 0)
        {
            matches.push({ line: index, start: from, length: needle.length });
            from = haystack.indexOf(needle,from + needle.length);
        }
    });

    return matches;
}

export function nextMatch(current: number, count: number, direction: 1 | -1): number
{
    if (count === 0)
    {
        return -1;
    }

    if (current < 0)
    {
        return direction === 1 ? 0 : count - 1;
    }

    return (current + direction + count) % count;
}

export function segmentsOf(text: string, lineMatches: Array<ILogMatch>, firstMatch: number): Array<ILogSegment>
{
    const segments: Array<ILogSegment> = [];
    let   at:       number             = 0;

    lineMatches.forEach((match,offset) =>
    {
        if (match.start > at)
        {
            segments.push({ text: text.substring(at,match.start), match: null });
        }

        segments.push({ text: text.substr(match.start,match.length), match: firstMatch + offset });
        at = match.start + match.length;
    });

    if (at < text.length || segments.length === 0)
    {
        segments.push({ text: text.substring(at), match: null });
    }

    return segments;
}

export interface IPodLogWindowState
{
    readonly pod:      string;
    readonly owner:    string;
    readonly z:        number;
    readonly offset:   number;
    readonly detached: boolean;
}

export interface IPodLogWindows
{
    readonly windows:    Array<IPodLogWindowState>;
    readonly nextZ:      number;
    readonly nextOffset: number;
}

export type PodLogWindowsAction =
    | { readonly type: "open";     readonly pod: string; readonly owner: string }
    | { readonly type: "focus";    readonly pod: string }
    | { readonly type: "close";    readonly pod: string }
    | { readonly type: "detached"; readonly pod: string; readonly detached: boolean }
    | { readonly type: "closeAttached" };

export const EMPTY_POD_LOG_WINDOWS: IPodLogWindows = { windows: [], nextZ: 300, nextOffset: 0 };

export function podLogWindowsReducer(state: IPodLogWindows, action: PodLogWindowsAction): IPodLogWindows
{
    switch (action.type)
    {
        case "open":
        {
            if (state.windows.some(w => w.pod === action.pod))
            {
                return podLogWindowsReducer(state,{ type: "focus", pod: action.pod });
            }

            const z: number = state.nextZ + 1;

            return {
                windows:    [...state.windows,{ pod: action.pod, owner: action.owner, z: z, offset: state.nextOffset, detached: false }],
                nextZ:      z,
                nextOffset: (state.nextOffset + 1) % 6,
            };
        }
        case "focus":
        {
            const z: number = state.nextZ + 1;

            return { ...state, nextZ: z, windows: state.windows.map(w => w.pod === action.pod ? { ...w, z: z } : w) };
        }
        case "close":
            return { ...state, windows: state.windows.filter(w => w.pod !== action.pod) };
        case "detached":
            return { ...state, windows: state.windows.map(w => w.pod === action.pod ? { ...w, detached: action.detached } : w) };
        case "closeAttached":
            return { ...state, windows: state.windows.filter(w => w.detached) };
        default:
            return state;
    }
}

export function formatLogTime(timestamp: string | null): string
{
    if (timestamp == null)
    {
        return "";
    }

    const time: Date = new Date(timestamp);

    if (Number.isNaN(time.getTime()))
    {
        return timestamp;
    }

    const pad = (n: number, width: number): string => String(n).padStart(width,"0");

    return pad(time.getHours(),2) + ":" + pad(time.getMinutes(),2) + ":" + pad(time.getSeconds(),2) + "." + pad(time.getMilliseconds(),3);
}

//////////////////////////////////////////////////////////////////////////////
