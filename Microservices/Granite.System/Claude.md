# Granite.System (System host)

## Overview

Granite.System hosts **SystemDescriptor**'s command and query modules in one pod, `Granite.System.ServiceHost`. It has no domain of its own: the host is a single flattened Spring context that imports `GraniteSystemDescriptorCommandModule` and `GraniteSystemDescriptorQueryModule` (`Microservices/Granite.SystemDescriptor/Claude.md`). Service paths (`/systemdescriptor-command-service/...`, `/systemdescriptor-query-service/...`), contracts, events and the `SystemDescriptor` table are SystemDescriptor's. This is the host Granite's Kubernetes overlays deploy; the individual SystemDescriptor hosts (8105/8106) remain available (root `CLAUDE.md`, "Hosts: grouped or individual").

## Project Structure

```
Granite.System/
├── Applications/
│   └── Granite.System.ServiceHost/   # port 8107, image granite-system-servicehost
├── Components/
│   └── Granite.System.Server/        # GraniteSystemServiceHostConfiguration
└── Tests/
    └── Granite.System.ServerTest/    # the context starts with bean overriding disabled
```

## Configuration

- `GraniteSystemServiceHostConfiguration extends GraniteGroupedCommandHostConfiguration` (the command base provides the outbox `IOutboxEventRepository` the event sender needs) and imports both SystemDescriptor modules. No seams of its own; base seams (`configureMapper`, `getTokenlessPathPatterns`, `securityFilterChain`, `jwtDecoder`, ...) come from `GraniteHostConfiguration`.
- The two modules share their mapping module through `SystemDescriptorMappingConfiguration` and have distinct OpenAPI groups (`SystemDescriptor Command`, `SystemDescriptor Query`), so the context needs no bean overriding.
- `SystemDescriptorSynchronizer` discovers the namespace once at start; each replica does, and an unchanged snapshot is not rewritten.

## Properties

- `application.properties`: `server.port=8107`, `spring.application.name=granite-system-servicehost`, `jakarta.persistence.persistence-unit=system-server-domain`, `spring.jpa.mapping-resources=SystemDescriptor.orm.xml,OutboxEvent.orm.xml`, `strata.health.base-path=/health`, springdoc at `/v3/api-docs` and `/swagger-ui`.
- One datasource, the **writer**: `granite-db-rw-<env>` in `local`/`development` (`ddl-auto=update`, the host owns the table there), `DB_HOST` (default `granite-pgbouncer`) in `test`/`production` (`ddl-auto=validate`). `test` and `production` also set `granite.systemdescriptor.databases.writer`/`.reader` from `DB_HOST`/`DB_READER_HOST`.

## Kubernetes

- Deployment and HPA `granite-system-servicehost` (labels `system: granite`, `microservice: system`, `role: service`; requests 500m / 768Mi, limits 2 / 1536Mi, HPA 1..2, probes on `/health/...` port 8107), ServiceAccount `granite-systemdescriptor` (read-only Role, `base/granite-systemdescriptor-rbac.yml`).
- The Services `granite-systemdescriptor-commandhost` and `granite-systemdescriptor-queryhost` select this pod (targetPort 8107), so Gateway routes, TLS SANs and Ingress paths are unchanged.
- The System view lists it with role `SERVICE` serving `systemdescriptor`.

## Testing

- `Granite.System.ServerTest` (`GraniteSystemServiceHostConfigurationTest`, H2): the context starts with `setAllowBeanDefinitionOverriding(false)` (as Spring Boot does) and holds both controllers, both services, the event sender, the synchronizer, the status checker and the pod log reader.
