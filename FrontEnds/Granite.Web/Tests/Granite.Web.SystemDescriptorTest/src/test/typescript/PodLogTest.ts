//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptorTest
//////////////////////////////////////////////////////////////////////////////

import { describe, expect, it } from "vitest";
import { EMPTY_POD_LOG_WINDOWS, clampRows, findMatches, logHistoryOf, mergeLines, nextMatch, podLogSettingsOf,
         podLogWindowsReducer, refreshSecondsOf, segmentsOf, trimTo } from "granite.web.systemdescriptor/PodLog";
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
        expect([clampRows(3,5,200),clampRows(300,5,200)]).toEqual([5,200]);
        expect([logHistoryOf(undefined),logHistoryOf(50),logHistoryOf(20000),logHistoryOf("2500")]).toEqual([5000,100,10000,2500]);
    });

    it("keeps one window per pod and closes only attached windows when the view leaves", () =>
    {
        let state = podLogWindowsReducer(EMPTY_POD_LOG_WINDOWS,{ type: "open", pod: "a", owner: "help" });

        state = podLogWindowsReducer(state,{ type: "open", pod: "b", owner: "db" });
        expect(state.windows.map(w => [w.pod,w.z,w.offset,w.detached])).toEqual([["a",301,0,false],["b",302,1,false]]);

        state = podLogWindowsReducer(state,{ type: "open", pod: "a", owner: "help" });
        expect(state.windows.length).toBe(2);
        expect(state.windows.find(w => w.pod === "a")!.z).toBe(303);

        state = podLogWindowsReducer(state,{ type: "detached", pod: "b", detached: true });
        state = podLogWindowsReducer(state,{ type: "closeAttached" });
        expect(state.windows.map(w => w.pod)).toEqual(["b"]);

        state = podLogWindowsReducer(state,{ type: "close", pod: "b" });
        expect(state.windows).toEqual([]);
    });

    it("normalizes the System preferences", () =>
    {
        expect(podLogSettingsOf(undefined)).toEqual({ history: 5000, rowsMin: 10, rowsMax: 100, rows: 30, width: 880, pollSeconds: 2 });
        expect(podLogSettingsOf({ rowsMin: 60, rowsMax: 20, rows: 90, width: 100, pollSeconds: 99, history: "700" }))
            .toEqual({ history: 700, rowsMin: 20, rowsMax: 60, rows: 60, width: 520, pollSeconds: 30 });
        expect(podLogSettingsOf({ rowsMin: 40, rowsMax: 200, rows: 12 }).rows).toBe(40);
        expect([refreshSecondsOf(undefined),refreshSecondsOf(0),refreshSecondsOf(1000)]).toEqual([15,0,300]);
    });
});

//////////////////////////////////////////////////////////////////////////////
