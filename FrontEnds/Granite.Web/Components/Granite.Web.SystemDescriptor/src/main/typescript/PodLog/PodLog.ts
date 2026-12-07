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
    const n: number = typeof value === "number" ? value : Number(value);

    if (!Number.isFinite(n))
    {
        return DEFAULT_LOG_HISTORY;
    }

    return Math.min(MAX_LOG_HISTORY,Math.max(MIN_LOG_HISTORY,Math.round(n)));
}

export function clampRows(value: number): number
{
    return Math.min(MAX_ROWS,Math.max(MIN_ROWS,Math.round(value)));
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
