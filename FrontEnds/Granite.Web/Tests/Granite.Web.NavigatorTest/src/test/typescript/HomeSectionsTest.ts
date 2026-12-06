//////////////////////////////////////////////////////////////////////////////
// Granite.Web.NavigatorTest
//////////////////////////////////////////////////////////////////////////////

import { describe, expect, it }                         from "vitest";
import { homeSections, homeViewOf, HOME_VIEW_PARAMETER } from "granite.web.navigator/Home";

describe("HomeSections", () =>
{
    it("offers Metrics then System", () =>
    {
        expect(homeSections.map(s => s.name)).toEqual(["Metrics","System"]);
        expect(HOME_VIEW_PARAMETER).toBe("view");
    });

    it("selects System only when asked and Metrics otherwise", () =>
    {
        expect(homeViewOf("system")).toBe("system");
        expect(homeViewOf("metrics")).toBe("metrics");
        expect(homeViewOf(null)).toBe("metrics");
        expect(homeViewOf("other")).toBe("metrics");
    });
});

//////////////////////////////////////////////////////////////////////////////
