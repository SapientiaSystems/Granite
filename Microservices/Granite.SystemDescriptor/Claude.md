# Granite.SystemDescriptor Microservice

## Overview

Granite.SystemDescriptor stores the systemdescriptor users send from the Help view (**Provide SystemDescriptor**): defects, problems, suggestions and kudos, each with its type-specific fields. Administrators review it in the SystemDescriptor grid and move each record through the status `NEW → SENT → RECEIVED`, with free-form `notes`. `markSystemDescriptorSent` and `markSystemDescriptorReceived` exist for a future `SystemDescriptorExporter` that forwards systemdescriptor to a team or tracker (not part of Granite yet). The service mirrors Granite.User: CQRS hosts, Service/Server/Client components (Java and TypeScript), entry configurations with seams, and `SystemDescriptorEvent`s published through the Transactional Outbox (topic `granite.systemdescriptorevent.avro`).

## Project Structure

```
Granite.SystemDescriptor/
├── Applications/
│   ├── Granite.SystemDescriptor.CommandHost/   # port 8105, /systemdescriptor-command-service
│   └── Granite.SystemDescriptor.QueryHost/     # port 8106, /systemdescriptor-query-service
├── Components/
│   ├── Granite.SystemDescriptor.Service/       # contracts, DTOs, SystemDescriptorEvent.avsc, TS mirror (granite.systemdescriptor.service)
│   ├── Granite.SystemDescriptor.Server/        # domain, application, platform, configuration
│   └── Granite.SystemDescriptor.Client/        # REST clients (Java + TS granite.systemdescriptor.client), Kafka receivers
└── Tests/
    ├── Granite.SystemDescriptor.ServiceTest/   # SystemDescriptorServiceTest fixture
    ├── Granite.SystemDescriptor.ServerTest/    # H2 server test, domain test
    ├── Granite.SystemDescriptor.ClientTest/    # fixture against live hosts (IntegrationStage)
    └── Granite.SystemDescriptor.TestSuite/
```

## Contract (Granite.SystemDescriptor.Service)

- `SystemDescriptorType` `DEFECT | PROBLEM | SUGGESTION | KUDOS`; `SystemDescriptorStatus` `NEW | SENT | RECEIVED`.
- `SystemDescriptorData {systemdescriptorId, userId, type, summary, details: Map<String,String>, status, notes, created, updated, sent, received}`. The `details` keys are the web form's fields (`stepsToReproduce`, `expectedBehavior`, `actualBehavior`; `description`, `impact`, `workaround`; `description`, `expectedBenefit`; `whatYouLike`, `additionalComments`).
- Commands (`ISystemDescriptorCommandService`, `/systemdescriptor-command-service/`):

| Endpoint | Request → Reply | Behavior |
|---|---|---|
| `POST /create-systemdescriptor` | `CreateSystemDescriptorRequest {systemdescriptor: CreateSystemDescriptorData {userId, type, summary, details}}` → `CreateSystemDescriptorReply {createdSystemDescriptor}` | `userId`, `type` and a non-blank summary (at most 512 characters) are required; status `NEW` |
| `POST /update-systemdescriptors` | `UpdateSystemDescriptorsRequest {systemdescriptor: List<UpdateSystemDescriptorData {systemdescriptorId, status, notes}>}` → plural reply | admin change: any status (stamping `sent`/`received` the first time), notes replaced |
| `POST /mark-systemdescriptor-sent` | `MarkSystemDescriptorSentRequest {systemdescriptorIds}` → plural reply | only `NEW` records; others fail |
| `POST /mark-systemdescriptor-received` | `MarkSystemDescriptorReceivedRequest {systemdescriptorIds}` → plural reply | only `SENT` records; others fail |

  Plural replies carry `requestedSystemDescriptorIds`, `failedSystemDescriptorIds` and `updatedSystemDescriptor`; `success` only when nothing failed. Every change fires `SystemDescriptorCreated`/`SystemDescriptorUpdated` → `SystemDescriptorEvent` in the outbox.
- Queries (`ISystemDescriptorQueryService`, `/systemdescriptor-query-service/`): `POST /find-systemdescriptor-by-ids` (`FindSystemDescriptorByIdsRequest {systemdescriptorIds}`), `POST /find-all-systemdescriptor` (`FindAllSystemDescriptorRequest {statuses}`; empty = all), newest first.

## Server

- `domain`: `SystemDescriptor` (`AbstractEntityAndDomainEventSource`; `changeStatus(status,at)`, `canMarkSent()`, `canMarkReceived()`), `SystemDescriptor.orm.xml` (table `SystemDescriptor`, `details` as JSON TEXT via `StringMapConverter`), `ISystemDescriptorRepository`/`SystemDescriptorRepository`, domain events.
- `application`: `SystemDescriptorCommandService`, `SystemDescriptorQueryService`, `MappingModule` (explicit `SystemDescriptor → SystemDescriptorData` converter), `ApplicationConfiguration`.
- `platform`: controllers, `OutboxEventSystemDescriptorEventSender`.
- `configuration`: `GraniteSystemDescriptorCommandModule` (controller, `systemdescriptorEventSender(IOutboxEventRepository)`, mapping `Module`, OpenAPI group `systemdescriptorCommandOpenApi()`) and `GraniteSystemDescriptorQueryModule`; the individual leaves `GraniteSystemDescriptorCommandHostConfiguration` / `GraniteSystemDescriptorQueryHostConfiguration` (no seams of their own; the base seams `configuration(Environment)`, `mapper()`/`configureMapper(ModelMapper)`, `clock()`, `securityFilterChain` (JWT check, `REQUIRED`), `jwtDecoder`, `getTokenlessPathPatterns(Environment)` and `createJwkSetRestOperations(...)` come from `GraniteHostConfiguration`); `GraniteSystemDescriptorCommandServerConfiguration` / `GraniteSystemDescriptorQueryServerConfiguration` are `@Deprecated` aliases. The `openApi()` seam is removed. Hosting: individual hosts below, or grouped in the Help hosts (`Microservices/Granite.Help/Claude.md`), which Granite's Kubernetes overlays deploy; the Services `granite-systemdescriptor-commandhost` / `-queryhost` point at the grouped pods.

## Hosts and environments

Both hosts serve HTTPS with the `granite-services` bundle and validate Session JWTs (`granite.security.jwt.jwk-set-uri`). They use the shared database of each environment (`granite-db-local`, `granite-db-dev`, `granite-db-test`, `granite-db-prod`; see the root CLAUDE.md); `test` and `production` use `ddl-auto=validate`, so the `SystemDescriptor` table must exist before rollout. The Gateway authorizes `/systemdescriptor-query-service/**` for users readers and `/systemdescriptor-command-service/**` for `ROLE_ADMIN` (`SCOPE_internal` only in `production`). The FEC calls both through the Gateway with its service token: the Help view's Provide SystemDescriptor (any signed-in user, stamped with the caller) and the SystemDescriptor review grid (`granite.web.systemdescriptor`).

## Style

Same as Granite.User (`//////` header/footer, `class` on its own line, return types on their own line, Allman braces, fluent setters, `(a,b)` call style, `Array<T>` in TypeScript).
