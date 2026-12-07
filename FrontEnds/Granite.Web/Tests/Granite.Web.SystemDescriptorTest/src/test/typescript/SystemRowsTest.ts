//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptorTest
//////////////////////////////////////////////////////////////////////////////

import { describe, expect, it }  from "vitest";
import { buildSystemRows, connectionsLabel, defaultExpanded, formatLag, formatStarted, groupState, isPodRow,
         serviceLabel, stateColor, stateLabel, toggle, upCount, visibleRows,
         GROUP_DATABASES, GROUP_FRONTENDS, GROUP_SERVICES } from "granite.web.systemdescriptor/View";
import type { SystemDescriptorData, SystemStatusData } from "granite.systemdescriptor.service/RequestReply";

const NOW: Date = new Date("2026-12-06T12:00:00Z");

const descriptor: SystemDescriptorData =
{
    systemKey: "granite-local",
    frontends: [{ name: "granite-web-apphost", application: "granite", hosts: ["granite.localhost"], minReplicas: 1, maxReplicas: 2 }],
    services:  [{ name: "granite-help-queryhost", role: "QUERY", hostedServices: ["content","feedback"], minReplicas: 1, maxReplicas: 2 },
                { name: "granite-gateway-servicehost", role: "GATEWAY", hostedServices: [], minReplicas: 1, maxReplicas: 2 }],
    databases: [{ name: "granite-db", type: "CNPG_CLUSTER", endpoint: "granite-db-rw:5432", database: "granite-db-local", access: "READ_WRITE", instances: 3 }],
};

const status: SystemStatusData =
{
    state:     "DEGRADED",
    frontends: [{ name: "granite-web-apphost", state: "UP", minReplicas: 1, maxReplicas: 2, desired: 1, current: 1, ready: 1, pods: [] }],
    services:  [{ name: "granite-help-queryhost", state: "DEGRADED", minReplicas: 1, maxReplicas: 2, desired: 2, current: 2, ready: 1,
                  pods: [{ name: "help-a", phase: "Running", ready: true, restarts: 0, started: "2026-12-06T10:00:00Z", node: "n1", readiness: "UP" },
                         { name: "help-b", phase: "Running", ready: false, restarts: 3, started: "2026-12-06T11:55:00Z", node: "n1", readiness: "DOWN" }] },
                { name: "granite-gateway-servicehost", state: "UP", minReplicas: 1, maxReplicas: 2, desired: 1, current: 1, ready: 1, pods: [] }],
    databases: [{ name: "granite-db", type: "CNPG_CLUSTER", state: "UP", connections: 12, maxConnections: 250,
                  instances: [{ pod: "granite-db-1", role: "PRIMARY", ready: true },
                              { pod: "granite-db-2", role: "REPLICA", ready: true, lagMs: 20 }],
                  connectionCounts: [{ user: "test-user", application: "PostgreSQL JDBC Driver", state: "idle", count: 10 }] }],
};

describe("SystemRows", () =>
{
    it("marks pod and instance rows with their pod and owner", () =>
    {
        const rows     = buildSystemRows(descriptor,status,NOW);
        const pod      = rows.find(r => r.name === "help-a")!;
        const instance = rows.find(r => r.name === "granite-db-2")!;

        expect([pod.pod,pod.owner,isPodRow(pod)]).toEqual(["help-a","granite-help-queryhost",true]);
        expect([instance.pod,instance.owner,isPodRow(instance)]).toEqual(["granite-db-2","granite-db",true]);
        expect(isPodRow(rows.find(r => r.rowKey === "service:granite-help-queryhost"))).toBe(false);
        expect(isPodRow(rows.find(r => r.kind === "connections"))).toBe(false);
        expect(isPodRow(null)).toBe(false);
    });

    it("builds a group per kind with its elements and their children", () =>
    {
        const rows = buildSystemRows(descriptor,status,NOW);

        expect(rows.filter(r => r.level === 0).map(r => r.rowKey)).toEqual([GROUP_FRONTENDS,GROUP_SERVICES,GROUP_DATABASES]);
        expect(rows.find(r => r.rowKey === GROUP_SERVICES)?.summary).toBe("1/2 up");
        expect(rows.find(r => r.rowKey === GROUP_SERVICES)?.state).toBe("DEGRADED");

        const help = rows.find(r => r.rowKey === "service:granite-help-queryhost")!;

        expect(help.tags).toEqual(["Content","Feedback"]);
        expect(help.kindLabel).toBe("query");
        expect([help.min,help.max,help.current]).toEqual([1,2,2]);
        expect(help.summary).toBe("1/2 ready");
        expect(rows.filter(r => r.parentKey === help.rowKey).map(r => r.name)).toEqual(["help-a","help-b"]);
        expect(rows.find(r => r.name === "help-b")?.detail).toBe("Running · 3 restarts · 5m · n1");
    });

    it("lists database instances and connection counts", () =>
    {
        const rows     = buildSystemRows(descriptor,status,NOW);
        const database = rows.find(r => r.rowKey === "database:granite-db")!;

        expect(database.summary).toBe("12 / 250 connections");
        expect(database.ready).toBe(2);
        expect(database.tags).toEqual(["granite-db-local"]);
        expect(rows.find(r => r.name === "granite-db-2")?.detail).toBe("lag 20 ms");
        expect(rows.find(r => r.kind === "connections")?.current).toBe(10);
    });

    it("hides the children of collapsed rows", () =>
    {
        const rows     = buildSystemRows(descriptor,status,NOW);
        const expanded = defaultExpanded(rows);

        expect(expanded.has("service:granite-help-queryhost")).toBe(true);
        expect(expanded.has("database:granite-db")).toBe(false);
        expect(visibleRows(rows,expanded).some(r => r.name === "granite-db-1")).toBe(false);
        expect(visibleRows(rows,toggle(expanded,"database:granite-db")).some(r => r.name === "granite-db-1")).toBe(true);
        expect(visibleRows(rows,new Set()).map(r => r.level)).toEqual([0,0,0]);
    });

    it("rolls up states", () =>
    {
        expect(groupState([])).toBe("UNKNOWN");
        expect(groupState(["UP","UP"])).toBe("UP");
        expect(groupState(["DOWN","DOWN"])).toBe("DOWN");
        expect(groupState(["UP","DOWN"])).toBe("DEGRADED");
        expect(upCount(["UP","DOWN","UP"])).toBe("2/3");
    });

    it("formats labels", () =>
    {
        expect(stateLabel("DEGRADED")).toBe("Degraded");
        expect(stateColor("DOWN")).toContain("red");
        expect(serviceLabel("session")).toBe("Session");
        expect(formatLag(25)).toBe("25 ms");
        expect(formatLag(2500)).toBe("2.5 s");
        expect(formatLag(null)).toBe("");
        expect(formatStarted("2026-12-04T12:00:00Z",NOW)).toBe("2d");
        expect(connectionsLabel(undefined)).toBe("");
        expect(connectionsLabel({ connections: 3 })).toBe("3 connections");
    });

    it("builds only empty groups without a descriptor", () =>
    {
        const rows = buildSystemRows(null,null,NOW);

        expect(rows).toHaveLength(3);
        expect(rows.every(r => r.summary === "none" && r.state === "UNKNOWN")).toBe(true);
    });
});

//////////////////////////////////////////////////////////////////////////////
