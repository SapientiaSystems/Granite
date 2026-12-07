//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Navigator
//////////////////////////////////////////////////////////////////////////////

export type HomeViewName = "metrics" | "system";

export interface IHomeSection
{
    readonly view:        HomeViewName;
    readonly name:        string;
    readonly description: string;
}

export const HOME_SUB_VIEW: string = "home";

export const HOME_VIEWS: ReadonlyArray<HomeViewName> = ["system","metrics"];

export const homeSections: Array<IHomeSection> =
[
    { view: "system",  name: "System",  description: "Services, pods and databases" },
    { view: "metrics", name: "Metrics", description: "Usage and activity" },
];

export function homeViewOf(value: string | null | undefined): HomeViewName
{
    return value === "metrics" ? "metrics" : "system";
}

//////////////////////////////////////////////////////////////////////////////
