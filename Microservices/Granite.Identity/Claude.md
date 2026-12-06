# Granite.Identity (grouped hosts)

## Overview

Granite.Identity hosts **User**, **Session** and **Client** in one Command pod and one Query pod. It has no domain of its own: each host is a single flattened Spring context that imports the services' modules (`GraniteUserCommandModule`, `GraniteSessionCommandModule`, `GraniteClientCommandModule`, and the Query modules) and declares their seams once. Service paths, contracts, events and tables are those of the three services (`Microservices/Granite.User/Claude.md`, `Microservices/Granite.Session/Claude.md`, `Microservices/Granite.Client/Claude.md`). These are the hosts Granite's Kubernetes overlays deploy; the individual User, Session and Client hosts remain available for applications that host them separately (root `CLAUDE.md`, "Hosts: grouped or individual").

## Project Structure

```
Granite.Identity/
├── Applications/
│   ├── Granite.Identity.CommandHost/   # port 8103, image granite-identity-commandhost
│   └── Granite.Identity.QueryHost/     # port 8104, image granite-identity-queryhost
├── Components/
│   └── Granite.Identity.Server/        # GraniteIdentityCommandHostConfiguration, GraniteIdentityQueryHostConfiguration
└── Tests/
    └── Granite.Identity.ServerTest/    # contract test: both contexts start with every bean their modules need; own-key token check
```

## Configuration

- `GraniteIdentityCommandHostConfiguration extends GraniteGroupedCommandHostConfiguration` imports the Session, User and Client command modules. Seams (one declaration each for the whole host):
  - shared: `applicationRoles()`, `applicationRolesStartupLog(ApplicationRolesManager)`, `twoFactorSettings(Environment)`
  - User: `passwordEncoder()`, `passwordPolicy(Environment)`, `loginLockoutPolicy(Environment)`, `userEventSender(IOutboxEventRepository)`, `userBootstrapper(...)`, `authorityRenamer(...)`, protected `bootstrapValues(Environment)` and `legacyAuthorityRenames()`
  - Client: `clientIdGenerator(Environment)`, `clientCallerSubject()`, `clientEventSender(IOutboxEventRepository)`
  - Session: `schemaInitializer(EntityManagerFactory)`, `sessionEventSender`, `loginCodeEmailSender`, `loginCodeTextSender`, `twoFactorLoginSettings`, `twoFactorStartupLog`, `jwtTokenService`, `jwkSetProvider`, `refreshTokenService`, `passwordLoginSettings`, `loginMethods`, `oktaSettings`, `oktaClient`, `sessionPurgeJob`, `serviceTokenProvider`, `serviceTokenIssuer`, `clientTokenIssuer`, `applicationLoginGate`, `requiredAuthoritiesCheck`, `oktaGroupMappingCheck`, `userCommandServiceClient`, `userQueryServiceClient`, `clientCommandServiceClient`; protected `graniteLoginGate`, `applications`, `clientAdminApplications`, `applicationGates`, `applicationRequiredAuthorities`, `createClientBuilder(...)`, and `createRequestLoggingFilter()` (token-path redaction)
- `GraniteIdentityQueryHostConfiguration extends GraniteGroupedQueryHostConfiguration` imports the three Query modules; seams `applicationRoles()`, `applicationRolesStartupLog`, `twoFactorSettings`, `passwordEncoder`, `loginLockoutPolicy`, `passwordPolicy`, `clientIdGenerator`, `clientCallerSubject`, `schemaInitializer`, `createRequestLoggingFilter()`.
- The default bodies come from `GraniteUserDefaults` and `GraniteSessionDefaults`, the same code the individual leaves use, so the two modes behave alike.
- The controllers take the in-process `ITransactional*` service types. Session's REST clients for User and Client implement the same service interfaces, and taking the plain interface would make the controller injection ambiguous in one context.
- Session still calls User and Client through the Gateway with its service token (`userCommandServiceClient`, `clientCommandServiceClient`), in grouped mode too: the Gateway stays the single place for authorization.

## Security

- One `SecurityFilterChain` (`REQUIRED` mode). The tokenless paths are the defaults plus Session Command's (`login`, `refresh`, `resolve-session`, `issue-service-token`, `oauth2/token`, `/.well-known/jwks.json`), contributed by `GraniteSessionCommandModule`. They stay tokenless for the whole host; every User and Client path requires a token.
- The Command host has no `granite.security.jwt.jwk-set-uri`: it verifies tokens against Session's own keys in process (`IJwkSetProvider` is an `ILocalJwkSetSource`). The Query host reads the JWKS from `https://granite-session-commandhost:443/.well-known/jwks.json`, which the Kubernetes Service routes to the Identity Command pod.

## Properties

- `application.properties`: `server.port` 8103 / 8104, `spring.application.name=granite-identity-{commandhost,queryhost}`, `jakarta.persistence.persistence-unit=identity-server-domain`, `spring.jpa.mapping-resources=User.orm.xml,Client.orm.xml,Session.orm.xml,OutboxEvent.orm.xml`, `strata.health.base-path=/health`, `springdoc.api-docs.path=/v3/api-docs`, `springdoc.swagger-ui.path=/swagger-ui` (groups User, Session, Client).
- `application-<profile>.properties` (Command): Session's profile properties (JWT keys, Okta, login methods, two-factor, service clients, client token, User and Client client hosts) plus User's `granite.user.bootstrap.*`, password policy and Client's `granite.client.*`. Set a property once for the whole host; for example `granite.two-factor.enabled` (`TWO_FACTOR_ENABLED`) now drives the Session and User halves together.
- Database: both hosts read and write the **writer** (`${DB_HOST:granite-db-rw-<env>}`), the Query host included, in every environment: its reads (the Gateway's revocation lookup, `get-session-output`, Session's user lookups at login and refresh) follow writes an instant earlier and must not see replica lag (root `CLAUDE.md`, "Writer and reader"). The Help hosts read the replicas.

## Kubernetes

- Deployments `granite-identity-commandhost` and `granite-identity-queryhost` (requests 500m / 768Mi, limits 2 / 1536Mi, JVM `-XX:MaxRAMPercentage=75.0`, HPA 1..2, probes on `/health/...`).
- The Command pod mounts `granite-session-jwt` and gets `FEC_SERVICE_CLIENT_SECRET_SHA256` and `AGENT_SERVICE_CLIENT_SECRET_SHA256`.
- Services `granite-user-*`, `granite-session-*` and `granite-client-*` select these pods (targetPort 8103 / 8104).
- The Okta mock patch is `oauth2-mock/identity-commandhost-okta-patch.yaml`.

## Testing

- `Granite.Identity.ServerTest` (`GraniteIdentityHostConfigurationTest`, `local` profile with H2 and Session's test PEM keys): both contexts start and provide every bean their modules need (a missing or ambiguous bean fails the start); a Session-minted service token is accepted by the Command host's own `JwtDecoder`.
- The services' own ServerTests cover behavior; they run against the individual leaves, which share the modules.
