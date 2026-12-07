//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptorTest
//////////////////////////////////////////////////////////////////////////////

import { describe, expect, it } from "vitest";
import { clampRows, findMatches, logHistoryOf, mergeLines, nextMatch, segmentsOf, trimTo } from "granite.web.systemdescriptor/PodLog";
import type { ILogLine } from "granite.web.systemdescriptor/PodLog";

function lines(...texts: Array<string>): Array<ILogLine>
{
    return texts.map((text,key) => ({ key: key, timestamp: null, text: text }));
}

describe("PodLog", () =>
{
    it("appends new lines with increasing keys and keeps only the history", () =>
    {
        const first  = mergeLines([],[{ timestamp: "2026-12-06T22:41:03Z", text: "a" },{ text: "b" }],3);
        const second = mergeLines(first,[{ text: "c" },{ text: "d" }],3);

        expect(first.map(l => [l.key,l.timestamp,l.text])).toEqual([[0,"2026-12-06T22:41:03Z","a"],[1,null,"b"]]);
        expect(second.map(l => l.text)).toEqual(["b","c","d"]);
        expect(second.map(l => l.key)).toEqual([1,2,3]);
        expect(mergeLines(second,[],2).map(l => l.text)).toEqual(["c","d"]);
        expect(trimTo(lines("x","y"),5).length).toBe(2);
    });

    it("finds every case-insensitive match in order", () =>
    {
        const matches = findMatches(lines("Pool starvation","no hit","pool POOL"),"pool");

        expect(matches).toEqual([{ line: 0, start: 0, length: 4 },{ line: 2, start: 0, length: 4 },{ line: 2, start: 5, length: 4 }]);
        expect(findMatches(lines("abc")," ")).toEqual([]);
    });

    it("moves between matches and wraps around", () =>
    {
        expect(nextMatch(-1,3,1)).toBe(0);
        expect(nextMatch(-1,3,-1)).toBe(2);
        expect(nextMatch(2,3,1)).toBe(0);
        expect(nextMatch(0,3,-1)).toBe(2);
        expect(nextMatch(0,0,1)).toBe(-1);
    });

    it("splits a line into plain and matched segments", () =>
    {
        const text    = "pool and pool";
        const matches = findMatches(lines(text),"pool");

        expect(segmentsOf(text,matches,4)).toEqual([
            { text: "pool", match: 4 },
            { text: " and ", match: null },
            { text: "pool", match: 5 }]);
    });

    it("clamps rows and history", () =>
    {
        expect([clampRows(3),clampRows(55.4),clampRows(500)]).toEqual([10,55,100]);
        expect([logHistoryOf(undefined),logHistoryOf(50),logHistoryOf(20000),logHistoryOf("2500")]).toEqual([5000,100,10000,2500]);
    });
});

//////////////////////////////////////////////////////////////////////////////
