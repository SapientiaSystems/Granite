# Granite.SystemDescriptor Microservice

## Overview

Granite.SystemDescriptor describes the running system and reports its live status. The description is **discovered from Kubernetes**: the command side reads the namespace's Deployments, HPAs, Services, Ingresses and CloudNativePG `Cluster`/`Pooler` resources and stores the result as one `SystemDescriptor` snapshot per namespace, at startup and when an administrator asks for a rediscovery. The query side returns the snapshot and, on demand, checks the live state of every element (pods, readiness, database instances, replication lag, connections, pooler load). It backs the Home view's System sub-view. CQRS hosts, Service/Server/Client components (Java and TypeScript) and `SystemDescriptorEvent`s through the Transactional Outbox (topic `granite.systemdescriptorevent.avro.<env>`) follow the other services.

## Project Structure

```
Granite.SystemDescriptor/
├── Applications/
│   ├── Granite.SystemDescriptor.CommandHost/   # port 8105, /systemdescriptor-command-service
│   └── Granite.SystemDescriptor.QueryHost/     # port 8106, /systemdescriptor-query-service
├── Components/
│   ├── Granite.SystemDescriptor.Service/       # contracts, DTOs, SystemDescriptorEvent.avsc, TS mirror (granite.systemdescriptor.service)
│   ├── Granite.SystemDescriptor.Server/        # domain, application, platform (Kubernetes discovery and status), configuration
│   └── Granite.SystemDescriptor.Client/        # REST clients (Java + TS granite.systemdescriptor.client), Kafka receivers
└── Tests/
    ├── Granite.SystemDescriptor.ServiceTest/   # SystemDescriptorServiceTest fixture
    ├── Granite.SystemDescriptor.ServerTest/    # H2 server test, domain, assembler and status tests
    ├── Granite.SystemDescriptor.ClientTest/    # fixture against live hosts (IntegrationStage)
    └── Granite.SystemDescriptor.TestSuite/
```

## Domain (flat descriptors)

- `SystemDescriptor` (`AbstractEntityAndDomainEventSource`, table `SystemDescriptor`): `systemKey` (the namespace, unique), `environment` (`DEPLOY_ENV`), `discovered`, `kubernetes` (whether the API answered), `version`, and three sets stored as JSON `TEXT` columns through `FrontEndDescriptorSetConverter`, `ServiceDescriptorSetConverter` and `DatabaseDescriptorSetConverter`. `rediscover(current)` always moves `discovered` and replaces the sets only when their content changed; it returns whether it did (only then `SystemDescriptorUpdated` is raised).
- `FrontEndDescriptor` and `ServiceDescriptor`: `name`, `displayName`, `deployment`, `image`, `minReplicas`, `maxReplicas` (from the HPA, else `spec.replicas`), `selector`, `healthPath`, `port`, `scheme` (the readiness probe); front ends add `application` and `hosts` (Ingress hosts), services add `role` (`ServiceRole` `COMMAND|QUERY|GATEWAY|FRONTENDCONTROLLER|OUTBOX`), `hostedServices` (the logical services whose Kubernetes Services select the pods, for example `user`, `session`, `client`) and `grouped`.
- `DatabaseDescriptor`: `name`, `displayName`, `type` (`DatabaseType` `CNPG_CLUSTER|POOLER|EXTERNAL`), `endpoint`, `database`, `access` (`READ_WRITE|READ_ONLY`), `instances`, `cluster` (a pooler's cluster), `maxConnections`.

## Contract (Granite.SystemDescriptor.Service)

| Endpoint | Request → Reply | Behavior |
|---|---|---|
| `POST /systemdescriptor-command-service/discover-system-descriptor` | `DiscoverSystemDescriptorRequest` → `DiscoverSystemDescriptorReply {descriptor, changed}` | discovers the namespace and creates or updates the snapshot |
| `POST /systemdescriptor-query-service/get-system-descriptor` | `GetSystemDescriptorRequest` → `GetSystemDescriptorReply {descriptor}` | the stored snapshot; fails when none was discovered yet |
| `POST /systemdescriptor-query-service/check-system-status` | `CheckSystemStatusRequest` → `CheckSystemStatusReply {descriptor, status}` | the snapshot (or a live discovery when none is stored) and its live `SystemStatusData` |

`SystemStatusData {checked, kubernetesAvailable, descriptorVersion, state, appeared, disappeared, frontends, services: List<WorkloadStatusData>, databases: List<DatabaseStatusData>}`. `WorkloadStatusData {name, state, minReplicas, maxReplicas, desired, current, ready, pods: List<PodStatusData {name, phase, ready, restarts, started, node, readiness}>}`. `DatabaseStatusData {name, type, state, connections, maxConnections, instances: List<DatabaseInstanceStatusData {pod, role (PRIMARY|REPLICA|POOLER), ready, lagMs}>, connectionCounts: List<ConnectionCountData {user, application, state, count}>, pooler: PoolerStatsData {clientsActive, clientsWaiting, serversActive, serversIdle}}`. `ElementState` is `UP|DEGRADED|DOWN|UNKNOWN`: a workload is `DOWN` without ready pods and `DEGRADED` below its desired count; a cluster is `DOWN` without a ready primary and `DEGRADED` below its instances; a pooler likewise; the system is `UP` when everything is, `DOWN` when everything is down, `UNKNOWN` when nothing could be checked, otherwise `DEGRADED`. `appeared`/`disappeared` list elements live now but not in the snapshot and the reverse.

## Server

- `domain`: the entity, descriptors, converters, `ISystemDescriptorRepository.findBySystemKey`, domain events.
- `application`: `SystemDescriptorCommandService`, `SystemDescriptorQueryService`, `MappingModule`, and the ports `ISystemDiscoverer` (`getSystemKey()`, `discover()`) and `ISystemStatusChecker` (`check(snapshot)`).
- `platform`:
  - `KubernetesInventoryReader` (fabric8 `kubernetes-client` 7.9.0 with the JDK HTTP client; in-cluster ServiceAccount or the local kubeconfig; no retries, `granite.systemdescriptor.timeout` default `PT2S`) reads the namespace into a `KubernetesInventory`; any API failure gives an unavailable inventory, and missing CloudNativePG CRDs give no clusters.
  - `SystemDescriptorAssembler` turns an inventory into a `SystemDescriptor`: Deployments labelled `system=granite` with a `microservice` label (`web` are front ends), CNPG clusters and poolers, the legacy `granite-pgbouncer`, and, when no cluster exists, the external writer and reader from `granite.systemdescriptor.databases.writer`/`.reader` (`host[:port]/database`; the `test` and `production` profiles set them from `DB_HOST`/`DB_READER_HOST`).
  - `KubernetesSystemStatusChecker` reads the inventory again, scrapes the CloudNativePG exporters on each pod (`http://<podIP>:9187/metrics` for instances: `cnpg_backends_total`, `cnpg_pg_replication_lag`, `cnpg_pg_settings_setting{name="max_connections"}`; `:9127/metrics` for poolers: `cnpg_pgbouncer_pools_{cl_active,cl_waiting,sv_active,sv_idle}` for the pooler's database) in parallel (`HttpMetricsReader`, `MetricSample` parses the Prometheus text), and probes external databases with a short JDBC connection (`JdbcExternalDatabaseProbe`: `pg_stat_activity` counts, `max_connections`, `pg_is_in_recovery()`, with the host's datasource credentials). `SystemStatusAssembler` combines it all; a missing metric leaves that figure null.
  - `SystemDescriptorSynchronizer` discovers once when the command context starts. `PlatformConfiguration` provides `SystemDescriptorSettings` (from the `Environment`), the reader, the discoverer and the checker; both modules import it.
- `configuration`: `GraniteSystemDescriptorCommandModule` (controller, event sender, synchronizer, mapping module, OpenAPI group `SystemDescriptor`) and `GraniteSystemDescriptorQueryModule`; individual leaves `GraniteSystemDescriptor{Command,Query}HostConfiguration` with no seams of their own, deprecated `...ServerConfiguration` aliases. Grouped hosting: the Help hosts (`Microservices/Granite.Help/Claude.md`).

Properties: `granite.systemdescriptor.kubernetes.enabled` (default `true`; tests set `false`), `granite.systemdescriptor.namespace` (default: the client's namespace), `granite.systemdescriptor.databases.writer`/`.reader`, `granite.systemdescriptor.metrics.instance-port` (9187), `.pooler-port` (9127), `granite.systemdescriptor.timeout`.

## Hosts, security and Kubernetes

Both hosts serve HTTPS with the `granite-services` bundle and validate Session JWTs. They use the shared database; `test` and `production` use `ddl-auto=validate`, so create the `SystemDescriptor` table (columns as in `SystemDescriptor.orm.xml`, the three sets as `TEXT`) before rollout. The Gateway authorizes `/systemdescriptor-query-service/**` for users readers and `/systemdescriptor-command-service/**` for `ROLE_ADMIN` (`SCOPE_internal` only in `production`) and refuses API client tokens on both. Kubernetes: the Help Deployments run as ServiceAccount `granite-systemdescriptor`, bound to the namespaced Role `granite-systemdescriptor-reader` (`get`, `list`, `watch` on pods, services, deployments, HPAs, ingresses, CloudNativePG clusters and poolers; `base/granite-systemdescriptor-rbac.yml`). The FEC reads it through the Gateway for the Home view's System sub-view (`Microservices/Granite.FrontEndController/CLAUDE.md`).

## Style

Same as Granite.User (`//////` header/footer, `class` on its own line, return types on their own line, Allman braces, fluent setters, `(a,b)` call style, `Array<T>` in TypeScript).
