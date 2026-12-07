//////////////////////////////////////////////////////////////////////////////
// Granite.Web.NavigatorTest
//////////////////////////////////////////////////////////////////////////////

import { describe, expect, it }                         from "vitest";
import { homeSections, homeViewOf, HOME_SUB_VIEW, HOME_VIEWS } from "granite.web.navigator/Home";

describe("HomeSections", () =>
{
    it("offers System then Metrics", () =>
    {
        expect(homeSections.map(s => s.name)).toEqual(["System","Metrics"]);
        expect(HOME_SUB_VIEW).toBe("home");
        expect(HOME_VIEWS).toEqual(homeSections.map(s => s.view));
    });

    it("selects Metrics only when asked and System otherwise", () =>
    {
        expect(homeViewOf("system")).toBe("system");
        expect(homeViewOf("metrics")).toBe("metrics");
        expect(homeViewOf(null)).toBe("system");
        expect(homeViewOf("other")).toBe("system");
    });
});

//////////////////////////////////////////////////////////////////////////////
