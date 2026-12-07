//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptor
//////////////////////////////////////////////////////////////////////////////

import type { DatabaseDescriptorData, DatabaseStatusData, ElementState, FrontEndDescriptorData,
              PodStatusData, ServiceDescriptorData, SystemDescriptorData, SystemStatusData,
              WorkloadStatusData } from "granite.systemdescriptor.service/RequestReply";

export type SystemRowKind = "group" | "frontend" | "service" | "database" | "pod" | "instance" | "connections";

export interface ISystemRow
{
    rowKey:       string;
    parentKey:    string | null;
    level:        number;
    kind:         SystemRowKind;
    name:         string;
    kindLabel:    string;
    detail:       string;
    tags:         Array<string>;
    min:          number | null;
    max:          number | null;
    current:      number | null;
    ready:        number | null;
    state:        ElementState;
    summary:      string;
    hasChildren:  boolean;
    pod?:         string;
    owner?:       string;
}

export const GROUP_FRONTENDS: string = "group:frontends";
export const GROUP_SERVICES:  string = "group:services";
export const GROUP_DATABASES: string = "group:databases";

const ROLE_LABELS: Record<string,string> =
{
    COMMAND:            "command",
    QUERY:              "query",
    GATEWAY:            "gateway",
    FRONTENDCONTROLLER: "front end controller",
    OUTBOX:             "outbox",
    SERVICE:            "command and query",
};

const DATABASE_LABELS: Record<string,string> =
{
    CNPG_CLUSTER: "cluster",
    POOLER:       "pooler",
    EXTERNAL:     "external",
};

export function stateOf(value: ElementState | null | undefined): ElementState
{
    return value ?? "UNKNOWN";
}

export function stateColor(state: ElementState): string
{
    switch (state)
    {
        case "UP":       return "var(--mantine-color-green-6)";
        case "DEGRADED": return "var(--mantine-color-orange-6)";
        case "DOWN":     return "var(--mantine-color-red-6)";
        default:         return "var(--mantine-color-gray-6)";
    }
}

export function stateLabel(state: ElementState): string
{
    switch (state)
    {
        case "UP":       return "Up";
        case "DEGRADED": return "Degraded";
        case "DOWN":     return "Down";
        default:         return "Unknown";
    }
}

export function serviceLabel(name: string): string
{
    return name.length === 0 ? name : name.charAt(0).toUpperCase() + name.slice(1);
}

export function formatLag(lagMs: number | null | undefined): string
{
    if (lagMs == null)
    {
        return "";
    }

    return lagMs < 1000 ? lagMs + " ms" : (lagMs / 1000).toFixed(1) + " s";
}

export function formatStarted(value: string | null | undefined, now: Date = new Date()): string
{
    if (value == null || value === "")
    {
        return "";
    }

    const started: Date = new Date(value);

    if (Number.isNaN(started.getTime()))
    {
        return value;
    }

    const minutes: number = Math.max(0,Math.floor((now.getTime() - started.getTime()) / 60000));

    if (minutes < 60)
    {
        return minutes + "m";
    }

    const hours: number = Math.floor(minutes / 60);

    return hours < 48 ? hours + "h" : Math.floor(hours / 24) + "d";
}

export function upCount(states: Array<ElementState>): string
{
    return states.filter(s => s === "UP").length + "/" + states.length;
}

export function groupState(states: Array<ElementState>): ElementState
{
    if (states.length === 0 || states.every(s => s === "UNKNOWN"))
    {
        return "UNKNOWN";
    }

    if (states.every(s => s === "UP"))
    {
        return "UP";
    }

    return states.every(s => s === "DOWN") ? "DOWN" : "DEGRADED";
}

export function isPodRow(row: ISystemRow | null | undefined): boolean
{
    return row != null && (row.kind === "pod" || row.kind === "instance") && row.pod != null && row.pod !== "";
}

function podRows(parentKey: string, owner: string, pods: Array<PodStatusData> | undefined, now: Date): Array<ISystemRow>
{
    return (pods ?? []).map((pod): ISystemRow => ({
        rowKey:      parentKey + "/pod:" + pod.name,
        parentKey:   parentKey,
        level:       2,
        kind:        "pod",
        name:        pod.name ?? "",
        kindLabel:   "pod",
        detail:      [pod.phase ?? "", (pod.restarts ?? 0) + " restarts", formatStarted(pod.started,now), pod.node ?? ""].filter(p => p !== "").join(" · "),
        tags:        [],
        min:         null,
        max:         null,
        current:     null,
        ready:       null,
        state:       stateOf(pod.readiness),
        summary:     pod.ready ? "Ready" : "Not ready",
        hasChildren: false,
        pod:         pod.name ?? "",
        owner:       owner,
    }));
}

function workloadRow(kind: "frontend" | "service", parentKey: string, name: string, kindLabel: string,
                     tags: Array<string>, detail: string, status: WorkloadStatusData | undefined,
                     min: number, max: number, now: Date): Array<ISystemRow>
{
    const rowKey: string            = kind + ":" + name;
    const pods:   Array<ISystemRow> = podRows(rowKey,name,status?.pods,now);

    return [
        {
            rowKey:      rowKey,
            parentKey:   parentKey,
            level:       1,
            kind:        kind,
            name:        name,
            kindLabel:   kindLabel,
            detail:      detail,
            tags:        tags,
            min:         status?.minReplicas ?? min,
            max:         status?.maxReplicas ?? max,
            current:     status?.current ?? null,
            ready:       status?.ready ?? null,
            state:       stateOf(status?.state),
            summary:     status == null ? "" : (status.ready ?? 0) + "/" + (status.desired ?? 0) + " ready",
            hasChildren: pods.length > 0,
        },
        ...pods,
    ];
}

function frontendRows(frontends: Array<FrontEndDescriptorData>, statuses: Array<WorkloadStatusData>, now: Date): Array<ISystemRow>
{
    return frontends.flatMap(f =>
        workloadRow("frontend",GROUP_FRONTENDS,f.name ?? "","frontend",f.hosts ?? [],f.application ?? "",
                    statuses.find(s => s.name === f.name),f.minReplicas ?? 0,f.maxReplicas ?? 0,now));
}

function serviceRows(services: Array<ServiceDescriptorData>, statuses: Array<WorkloadStatusData>, now: Date): Array<ISystemRow>
{
    return services.flatMap(s =>
        workloadRow("service",GROUP_SERVICES,s.name ?? "",ROLE_LABELS[s.role ?? ""] ?? "service",
                    (s.hostedServices ?? []).map(serviceLabel),s.image ?? "",
                    statuses.find(w => w.name === s.name),s.minReplicas ?? 0,s.maxReplicas ?? 0,now));
}

export function connectionsLabel(status: DatabaseStatusData | undefined): string
{
    if (status?.connections == null)
    {
        return "";
    }

    return status.maxConnections == null
        ? status.connections + " connections"
        : status.connections + " / " + status.maxConnections + " connections";
}

function databaseRows(databases: Array<DatabaseDescriptorData>, statuses: Array<DatabaseStatusData>): Array<ISystemRow>
{
    return databases.flatMap(d =>
    {
        const rowKey:   string                         = "database:" + d.name;
        const status:   DatabaseStatusData | undefined = statuses.find(s => s.name === d.name);
        const pooler                                   = status?.pooler;
        const children: Array<ISystemRow>              =
        [
            ...(status?.instances ?? []).map((i): ISystemRow => ({
                rowKey:      rowKey + "/instance:" + i.pod,
                parentKey:   rowKey,
                level:       2,
                kind:        "instance",
                name:        i.pod ?? "",
                kindLabel:   (i.role ?? "").toLowerCase(),
                detail:      i.lagMs == null ? "" : "lag " + formatLag(i.lagMs),
                tags:        [],
                min:         null,
                max:         null,
                current:     null,
                ready:       null,
                state:       i.ready ? "UP" : "DOWN",
                summary:     i.ready ? "Ready" : "Not ready",
                hasChildren: false,
                pod:         i.pod ?? "",
                owner:       d.name ?? "",
            })),
            ...(status?.connectionCounts ?? []).map((c,index): ISystemRow => ({
                rowKey:      rowKey + "/connections:" + index,
                parentKey:   rowKey,
                level:       2,
                kind:        "connections",
                name:        (c.user ?? "") + (c.application ? " · " + c.application : ""),
                kindLabel:   "connections",
                detail:      c.state ?? "",
                tags:        [],
                min:         null,
                max:         null,
                current:     c.count ?? 0,
                ready:       null,
                state:       "UP",
                summary:     String(c.count ?? 0),
                hasChildren: false,
            })),
        ];
        const poolerDetail: string =
            pooler == null
                ? ""
                : "clients " + pooler.clientsActive + " active, " + pooler.clientsWaiting + " waiting · servers "
                  + pooler.serversActive + " active, " + pooler.serversIdle + " idle";

        const row: ISystemRow =
            {
                rowKey:      rowKey,
                parentKey:   GROUP_DATABASES,
                level:       1,
                kind:        "database",
                name:        d.name ?? "",
                kindLabel:   DATABASE_LABELS[d.type ?? ""] ?? "database",
                detail:      [d.endpoint ?? "",d.access === "READ_ONLY" ? "reader" : "writer",poolerDetail].filter(p => p !== "").join(" · "),
                tags:        d.database == null ? [] : [d.database],
                min:         d.instances ?? null,
                max:         d.instances ?? null,
                current:     status?.instances?.length ?? null,
                ready:       status?.instances == null ? null : status.instances.filter(i => i.ready).length,
                state:       stateOf(status?.state),
                summary:     connectionsLabel(status),
                hasChildren: children.length > 0,
            };

        return [row,...children];
    });
}

function groupRow(rowKey: string, name: string, children: Array<ISystemRow>): ISystemRow
{
    const states: Array<ElementState> = children.filter(c => c.level === 1).map(c => c.state);

    return {
        rowKey:      rowKey,
        parentKey:   null,
        level:       0,
        kind:        "group",
        name:        name,
        kindLabel:   "",
        detail:      "",
        tags:        [],
        min:         null,
        max:         null,
        current:     null,
        ready:       null,
        state:       groupState(states),
        summary:     states.length === 0 ? "none" : upCount(states) + " up",
        hasChildren: states.length > 0,
    };
}

export function buildSystemRows(descriptor: SystemDescriptorData | null | undefined,
                                status: SystemStatusData | null | undefined,
                                now: Date = new Date()): Array<ISystemRow>
{
    const frontends: Array<ISystemRow> = frontendRows(descriptor?.frontends ?? [],status?.frontends ?? [],now);
    const services:  Array<ISystemRow> = serviceRows(descriptor?.services ?? [],status?.services ?? [],now);
    const databases: Array<ISystemRow> = databaseRows(descriptor?.databases ?? [],status?.databases ?? []);

    return [
        groupRow(GROUP_FRONTENDS,"Frontends",frontends),
        ...frontends,
        groupRow(GROUP_SERVICES,"Services",services),
        ...services,
        groupRow(GROUP_DATABASES,"Databases",databases),
        ...databases,
    ];
}

export function visibleRows(rows: Array<ISystemRow>, expanded: ReadonlySet<string>): Array<ISystemRow>
{
    const byKey: Map<string,ISystemRow> = new Map(rows.map(r => [r.rowKey,r]));

    return rows.filter(row =>
    {
        let parent: string | null = row.parentKey;

        while (parent != null)
        {
            if (!expanded.has(parent))
            {
                return false;
            }

            parent = byKey.get(parent)?.parentKey ?? null;
        }

        return true;
    });
}

export function defaultExpanded(rows: Array<ISystemRow>): Set<string>
{
    return new Set(rows.filter(r => r.kind === "group" || (r.level === 1 && r.state !== "UP" && r.hasChildren)).map(r => r.rowKey));
}

export function toggle(expanded: ReadonlySet<string>, rowKey: string): Set<string>
{
    const next: Set<string> = new Set(expanded);

    if (next.has(rowKey))
    {
        next.delete(rowKey);
    }
    else
    {
        next.add(rowKey);
    }

    return next;
}

//////////////////////////////////////////////////////////////////////////////
