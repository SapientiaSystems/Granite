# Granite

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)
[![Build Status](https://img.shields.io/badge/build-passing-brightgreen.svg)]()
[![Release](https://img.shields.io/badge/release-2.0.0-blue.svg)](https://github.com/SapientiaSystems/Granite/releases/tag/v2.0.0)
[![Snapshot](https://img.shields.io/badge/snapshot-2.1.0--SNAPSHOT-orange.svg)]()

Granite is a reusable, multi-service Spring Boot backend with a React web front end, built on the Strata Framework Set. It provides the parts every business application needs: users, sessions with password and Okta login, a role catalog, preferences, API clients, help content, feedback, surveys and a virtual assistant, all behind one Gateway that performs authentication and authorization. Applications (for example Poplar) reuse Granite by extending each service's entry configuration and overriding its seams, and by composing their own web app from Granite's published React components.

## Purpose

- Give applications a secure, production-ready foundation (identity, sessions, authorization, auditability) so they can focus on their own domain.
- Keep the extension surface explicit: Java seams on entry configurations, Gateway hooks, and published TypeScript components.
- Apply the Strata conventions (request/reply services, command/query hosts, transactional outbox, front-end controller) consistently across services.

## Features

- **Gateway Security Split**: the Gateway performs all authentication and every role/path rule; service hosts only verify the JWT (signature, expiry, issuer, audience) through one shared `GraniteJwtCheckSecurity` chain
- **Sessions and Login**: password and Okta login, switchable per environment; optional two-factor login (a one-time code by email or text after the password, off by default, with exempt accounts); server-side sessions bound to an application, `__Host-` cookies, change password, admin session management
- **Role Catalog**: one `ApplicationRolesManager` per application with a role hierarchy; Granite owns `ROLE_ADMIN` and `ROLE_CLIENT_ADMIN`
- **Service Tokens**: the FrontEndController and the Agent call services with client-credential tokens (`SCOPE_internal`); the Agent can act for a user with short-lived delegated tokens
- **Preferences**: per-user, typed preferences declared on the server and edited through `usePreference` on the web side
- **API Clients**: OAuth2 client-credentials token endpoint, admin-managed Clients, self-service secret rotation, and ClientHost, a separate web app for client administrators
- **Help Services**: Feedback, Survey, Content (Markdown help with search), Agent (Claude-backed assistant with approval for mutating tools); SystemDescriptor (the system discovered from Kubernetes, with live pod and database status and admin pod log tailing) runs in its own System host
- **Several Applications in One Browser**: per-application hostnames, cookie prefixes and JWT issuer/audience with Okta single sign-on
- **Transactional Outbox**: every service's events go through one shared outbox relayed to Kafka
- **Container Images and Kubernetes**: Jib images for every host and test suite, Docker images for the web apps, kustomize overlays per environment with Maple-style image tags

## Architecture

Every browser and API-client call enters through the Gateway. The FrontEndController (FEC) serves the web apps' typed operations and reaches the User, Session and help services through the Gateway with its own service token.

```
Browser ──► Ingress ──► Granite.Web.AppHost / ClientHost (static app, config.js)
                   └──► Gateway ──► FrontEndController (User/Admin hosts)
                            │            └──► Gateway ──► User, Session, Client, Feedback,
                            │                              Survey, Content, Agent (Command/Query)
                            ├──► Session (resolve-session, revocation check, JWKS)
                            └──► application paths (configureApplicationRoutes)

Services ──► PgBouncer (granite-pgbouncer, 100 server connections) ──► PostgreSQL (one database per environment)
          local, development: command hosts, Outbox, Identity query hosts ──► granite-db-rw-<env> ──► CloudNativePG primary
                              Help query hosts ──► granite-db-ro-<env> ──► CloudNativePG replicas (2, synchronous ANY 1)
Outbox   ──► Kafka
Session  ──► Okta
```

| Call | Route |
|---|---|
| Browser to services | Gateway |
| FEC to User and Session | Gateway, FEC service token |
| Session to User | Gateway, Session service token |
| Session to Client Command `verify-client-credentials` | Gateway, Session service token |
| API client (token request, calls with the token) | Gateway only |
| Gateway to Session `resolve-session` and revocation check | direct |
| Gateway and hosts to Session JWKS | direct |
| Session to Okta; services to Kafka | direct |
| Services to PostgreSQL | `test`/`production`: through PgBouncer (`granite-pgbouncer`) or a managed writer/reader; `local`/`development`: CloudNativePG Poolers `granite-db-rw-<env>` (commands, Outbox, Identity queries) and `granite-db-ro-<env>` (Help queries) |

The detailed security model (tokenless paths, production Ingress, rate limits) is in [CLAUDE.md](CLAUDE.md#security-split-and-call-routing).

## Components

Each microservice has `Service` (request/reply types, Java and TypeScript), `Server` (configuration, services, repositories), `Client` (Java and TypeScript REST clients) and `TestSuite` components, plus Spring Boot hosts. User, Session and Client also run together in the grouped **Granite.Identity** hosts (CommandHost 8103, QueryHost 8104), and Content, Agent, Feedback, Survey and SystemDescriptor in the grouped **Granite.Help** hosts (CommandHost 8101, QueryHost 8102); Granite's Kubernetes overlays deploy the grouped hosts (four pods instead of sixteen), and the individual hosts stay available. See [Microservices/Granite.Identity/Claude.md](Microservices/Granite.Identity/Claude.md) and [Microservices/Granite.Help/Claude.md](Microservices/Granite.Help/Claude.md). Service-specific documentation lives next to the code (`Microservices/<Service>/CLAUDE.md` or `Claude.md`).

### Granite.User

Users, passwords and per-user values (including preferences). Hosts: CommandHost (8083), QueryHost (8084). Seams on `GraniteUserCommandHostConfiguration` and `GraniteUserQueryHostConfiguration` (`applicationRoles()`, password and lockout policies, bootstrap), or on the grouped Identity hosts. See [Microservices/Granite.User/Claude.md](Microservices/Granite.User/Claude.md).

### Granite.Session

Sessions, password and Okta login, optional two-factor login codes, JWT issuing and JWKS, service and delegated tokens, and the OAuth2 client-credentials token endpoint. Hosts: CommandHost (8088), QueryHost (8089). See [Microservices/Granite.Session/Claude.md](Microservices/Granite.Session/Claude.md).

### Granite.Client

API Clients: id, hashed secret, catalog roles, owners, expiry and rotation. Hosts: CommandHost (8097), QueryHost (8098). Seams on `GraniteClientCommandHostConfiguration` and `GraniteClientQueryHostConfiguration` (`applicationRoles()`, `clientIdGenerator(Environment)`), or on the grouped Identity hosts. See [Microservices/Granite.Client/Claude.md](Microservices/Granite.Client/Claude.md).

### Granite.Feedback and Granite.Survey

User feedback (defects, suggestions, kudos) and satisfaction surveys with admin review. Hosts: Feedback CommandHost (8086) / QueryHost (8087), Survey CommandHost (8091) / QueryHost (8092).

### Granite.SystemDescriptor

The system's frontends, services and databases, discovered from Kubernetes and stored as a snapshot, plus a live status check (pods, readiness, CloudNativePG instances, replication lag, connections, poolers) behind the Home view's System sub-view, and admin pod log tailing. Hosts: CommandHost (8105), QueryHost (8106), or `Granite.System.ServiceHost` (8107, both in one pod). See [Microservices/Granite.SystemDescriptor/Claude.md](Microservices/Granite.SystemDescriptor/Claude.md).

### Granite.Content

Markdown help and guides, synchronized from the classpath at start and searchable by the caller's roles. Hosts: CommandHost (8093), QueryHost (8094), or the grouped Help hosts. Seams: `contentSources()`, `contentSearchEngine()`.

### Granite.Agent

The virtual assistant: conversations, a Claude-backed agent loop, and tools that read help content or (with the user's approval) change data through services. Hosts: CommandHost (8095), QueryHost (8096), or the grouped Help hosts. Seams on `GraniteAgentCommandHostConfiguration` (or `GraniteHelpCommandHostConfiguration`): `agentProvider(Environment)`, `agentTools(Environment,Supplier<String>)`, `agentSystemPrompt()`.

### Granite.FrontEndController

Typed, per-subject operations for the web apps (`get<Subject>Output` / `handle<Subject>Input`) built on Strata.FrontEndController. Sets and clears the session cookie. Hosts: UserHost (8081, `/frontendcontroller-user-service`), AdminHost (8082, `/frontendcontroller-admin-service`). See [Microservices/Granite.FrontEndController/CLAUDE.md](Microservices/Granite.FrontEndController/CLAUDE.md).

### Granite.Gateway

Spring Cloud Gateway: authentication, CSRF, session resolution, every authorization rule, rate limits and routing. Host: ServiceHost (8181). Seams: `configureApplicationRoutes`, `configureApplicationAuthorization`, `getUsersReaderAuthorities`, `getClientApplicationPathPatterns`. See [Microservices/Granite.Gateway/CLAUDE.md](Microservices/Granite.Gateway/CLAUDE.md).

### Granite.Outbox

The single relay of every service's outbox events to Kafka. Host: ServiceHost (8085).

### Granite.Foundation

Shared Java code: the role catalog (`ApplicationRolesManager`, `GraniteApplicationRolesManagerSupplier`), the JWT check chain (`GraniteJwtCheckSecurity`), `GraniteAuthorities`, cookie names and client settings.

### Granite.Web

The React 19 / Mantine front end: published components (`granite.web.authentication`, `.user`, `.client`, `.session`, `.feedback`, `.survey`, `.content`, `.agent`, `.account`, `.navigator`) and two Vite applications, `Granite.Web.AppHost` (the Granite app) and `Granite.Web.ClientHost` (the client-admin app). See [FrontEnds/Granite.Web/CLAUDE.md](FrontEnds/Granite.Web/CLAUDE.md).

### Granite.Kubernetes

Kustomize base and overlays (`local`, `development`, `test`, `production`), one namespace per environment (`granite-local`, `granite-dev`, `granite-test`, `granite-prod`), the PgBouncer connection pool in front of PostgreSQL (`Shared/Granite.Kubernetes/pgbouncer/<env>`, transaction pooling, 100 server connections, applied by `granite-system-deploy`), the local CloudNativePG cluster `granite-db` with a write primary, two RAM-cached replicas, Barman Cloud backups and Prometheus monitoring (`Shared/Granite.Kubernetes/database/<env>`, see "Local database (CloudNativePG)" in `CLAUDE.md`), and the build, deploy, tag and monitoring scripts under `Shared/Granite.Kubernetes/scripts`. See [Shared/Granite.Kubernetes/IMAGE-TAGGING.md](Shared/Granite.Kubernetes/IMAGE-TAGGING.md).

## REST Endpoints

All operations are `POST` with JSON bodies, reached through the Gateway.

| Service path | Operations |
|---|---|
| `/frontendcontroller-user-service`, `/frontendcontroller-admin-service` | `get-/handle-` pairs for Users, Session, Sessions, Preferences, Home, System, Clients, Owned clients, Feedback, Feedback review, Survey, Survey review, Content, Agent |
| `/user-command-service`, `/user-query-service` | user create/update/delete, password, values; user queries |
| `/session-command-service` | `login`, `refresh`, `logout`, Okta start/complete, `verify-login-code`, `issue-service-token`, `issue-delegated-token`, `oauth2/token`, `/.well-known/jwks.json` |
| `/session-query-service` | session queries, `find-sessions-by-key` |
| `/client-command-service`, `/client-query-service` | Client administration, `rotate-own-client-secret`, `verify-client-credentials` |
| `/feedback-*-service`, `/survey-*-service`, `/content-*-service`, `/agent-*-service` | the help services |
| `/outbox-service` | outbox administration |

The production overlay publishes only the FEC paths, `/gateway-service`, the token endpoint and `rotate-own-client-secret`; see [CLAUDE.md](CLAUDE.md#security-split-and-call-routing). The full FEC operation table is in [Microservices/Granite.FrontEndController/CLAUDE.md](Microservices/Granite.FrontEndController/CLAUDE.md#typed-operations).

## Installation

The current release is **2.0.0**, built against Strata.Foundation, Strata.Client, Strata.Server and Strata.FrontEndController **1.0.0** and Strata.Outbox **1.1.0**. To try the latest development build, use `2.1.0-SNAPSHOT` instead (see [Versioning](#versioning)). Upgrading from 1.1.0: see the [2.0.0 release notes](docs/releases/2.0.0.md).

### Gradle

```gradle
dependencies {
    implementation 'granite.foundation:granite-foundation-core:2.0.0'
    implementation 'granite.identity:granite-identity-server:2.0.0'
    implementation 'granite.help:granite-help-server:2.0.0'
    implementation 'granite.system:granite-system-server:2.0.0'
    implementation 'granite.frontendcontroller:granite-frontendcontroller-server:2.0.0'
    implementation 'granite.gateway:granite-gateway-server:2.0.0'
}
```

Every service publishes `granite.<service>:granite-<service>-service`, `-client`, `-server` and `-testsuite`; Foundation publishes `granite-foundation-core` and `granite-foundation-testsuite`; the Gateway, the Outbox and the grouped hosts (`granite.identity:granite-identity-server` for User, Session and Client, `granite.help:granite-help-server` for Content, Agent, Feedback and Survey, `granite.system:granite-system-server` for SystemDescriptor) publish `-server` only. A host that runs one service on its own depends on that service's `-server` instead (for example `granite.user:granite-user-server:2.0.0`).

### Maven

```xml
<dependency>
    <groupId>granite.user</groupId>
    <artifactId>granite-user-server</artifactId>
    <version>2.0.0</version>
</dependency>
```

### TypeScript (npm / yarn)

The TypeScript packages are published to npmjs.org. Install them by dist-tag:

```bash
# Current release (2.0.0)
npm install granite.web.authentication@release-2.0.0 granite.web.account@release-2.0.0 granite.web.systemdescriptor@release-2.0.0

# Latest development snapshot (2.1.0)
npm install granite.web.authentication@snapshot-2.1.0 granite.web.account@snapshot-2.1.0

# or, with yarn
yarn add granite.web.authentication@release-2.0.0 granite.web.user@release-2.0.0 granite.web.client@release-2.0.0
```

The service-level packages (`granite.<service>.service`, `granite.<service>.client`, `granite.frontendcontroller.service` / `.client`) use the same dist-tags.

### Docker Images

All 37 images (every host, the grouped Identity, Help and System hosts, every test suite and the two web apps) are published to GitHub Container Registry under one tag per build, `<version>-<yyyyMMddHHmmss>-<local|dev|test|prod>`; there is no `latest`.

```bash
docker pull ghcr.io/johnliebenau/granite/granite-gateway-servicehost:2.0.0-SNAPSHOT-20261210010943-dev
docker pull ghcr.io/johnliebenau/granite/granite-system-servicehost:2.0.0-SNAPSHOT-20261210010943-dev
docker pull ghcr.io/johnliebenau/granite/granite-web-apphost:2.0.0-SNAPSHOT-20261210010943-dev
```

### Kubernetes

```bash
# Build every image locally (tag <version>-<timestamp>-local, written to .build/image-tag)
Shared/Granite.Kubernetes/scripts/granite-build-images.sh --environment local

# Deploy to docker-desktop, namespace granite-local
Shared/Granite.Kubernetes/scripts/granite-system-deploy.sh local --wait
```

`development` deploys a `-dev` tag (`--tag`), `test` and `production` deploy the `IMAGE_TAG` committed in their overlay. PowerShell equivalents (`.ps1`) exist for every script.

### Repository Configuration

The jars (Granite and Strata) are published to GitHub Packages:

```gradle
repositories {
    maven {
        name "GitHubPackages"
        url "https://maven.pkg.github.com/StrataFrameworkSet/repository"
        credentials {
            username = System.getenv("REPOSITORY_USER")
            password = System.getenv("REPOSITORY_PASSWORD")
        }
    }
}
```

## Versioning

| | Development snapshot | Release |
|---|---|---|
| Maven jars | `X.Y.0-SNAPSHOT` (e.g. `2.1.0-SNAPSHOT`) | `X.Y.0` (e.g. `2.0.0`) |
| npm packages | `X.Y.0-snapshot.<timestamp>`, dist-tag `snapshot-X.Y.0` | `X.Y.0-release.<timestamp>`, dist-tags `release-X.Y.0` and `latest` |
| Docker images | `<version>-<yyyyMMddHHmmss>-local` (developer) or `-dev` (pipeline) | promoted by retag to `-test` and `-prod` (same digest) |

The version is set once in `gradle/granite-versions.gradle` (`major`, `minor`, `patch`), which also pins the Strata versions.

- `.github/workflows/build-pipeline.yml` runs on `development` and `release-*` (pull requests build and test, and publish nothing). Its stages are:
  - **prepare-build-tag**: computes the build's image tag
  - **java-commit-stage** and **typescript-commit-stage**, in parallel: the Gradle build and tests push every host and test-suite image; the TypeScript build and tests run against a throwaway Verdaccio in the runner, then the web images are pushed and `publish-npm.js` publishes the built tarballs to npmjs
  - **java-integration-stage** and **java-acceptance-stage**: placeholders
  - **deploy-stage**: publishes the snapshot jars to GitHub Packages
  - **cleanup-failed-build**: on failure, deletes that build's `-dev` images
- `.github/workflows/image-promotion.yml` (manual) retags a `-dev` build to `-test`, or `-test` to `-prod`; then set `IMAGE_TAG` in the `test` or `production` overlay and commit it.

To release `X.Y.0`:

1. Merge `development` into `release-X.Y`; the build pipeline publishes the snapshot.
2. Run `./granite-promote.sh --version X.Y.0 --dry-run` (or `.\granite-promote.ps1 -Version X.Y.0 -DryRun`), check the output, then run it without the dry-run flag. Jars are republished as `X.Y.0`; each npm package is published as `X.Y.0-release.<timestamp>` with dist-tags `release-X.Y.0` and `latest`, and its `granite.*` and `strata.*` `snapshot-X.Y.0` dependencies become `release-X.Y.0`. Every Granite dependency must itself be a release first (1.1.0 pinned Strata.Outbox 1.1.0). On Windows prefer the `.ps1`: Git Bash's bundled curl can fail mid-run with `getaddrinfo() thread failed to start`.
3. Promote the images with `granite-image-tags promote` or the image-promotion workflow.
4. Tag the commit `vX.Y.0`.
5. Move `development` to the next minor version.

## Usage

The walkthrough below builds a hypothetical application, **Poplar**, on Granite. Each step names the seam to override; the per-service documentation lists every seam.

### 1. Depend on Granite

Each Poplar host depends on the matching Granite `-server` artifact (Gradle above), and the Poplar web app depends on the Granite web components:

```json
"dependencies": {
    "granite.web.authentication": "release-2.0.0",
    "granite.web.account": "release-2.0.0",
    "granite.web.user": "release-2.0.0",
    "granite.web.client": "release-2.0.0",
    "granite.web.systemdescriptor": "release-2.0.0"
}
```

### 2. Role Catalog

An application provides one role catalog and returns it from `applicationRoles()` on the four hosts that use it: User, Session, FrontEndController and Client. Role names are `ROLE_` plus UPPER_SNAKE; `ROLE_ADMIN` and `ROLE_CLIENT_ADMIN` are Granite's reserved core roles and must not be redefined.

```java
public
class PoplarApplicationRolesManagerSupplier
    implements Supplier<ApplicationRolesManager>
{
    public static final String PLANNER = "ROLE_POPLAR_PLANNER";
    public static final String READER  = "ROLE_POPLAR_READER";

    @Override
    public ApplicationRolesManager
    get()
    {
        return
            new ApplicationRolesManager(
                List.of(
                    new RoleDefinition(PLANNER,"Planner",Set.of(READER)),
                    new RoleDefinition(READER,"Reader",Set.of())),
                READER);
    }
}
```

Each host logs the catalog's role names once at startup, so a host left on a different catalog is visible in the logs.

### 3. Extend the Service Hosts

A Poplar host extends a Granite host configuration and overrides the seams it needs. For the grouped Identity CommandHost (User, Session and Client in one pod; one override covers all three):

```java
@Configuration
public
class HostConfiguration
    extends GraniteIdentityCommandHostConfiguration
{
    @Bean
    @SingletonScoped
    @Override
    public ApplicationRolesManager
    applicationRoles()
    {
        return new PoplarApplicationRolesManagerSupplier().get();
    }
}
```

Seams are Java overrides of `@Bean` or protected methods, because Spring Boot forbids redefining imported bean names. The Identity QueryHost (`GraniteIdentityQueryHostConfiguration`) returns the same catalog. A Poplar that hosts a service on its own extends that service's leaf instead (for example `GraniteUserCommandHostConfiguration`); the former `Granite<Svc>{Command,Query}ServerConfiguration` names remain as deprecated aliases. The FrontEndController follows the same pattern. Root `CLAUDE.md`, "Hosts: grouped or individual", lists the classes and the breaking changes.

### 4. FrontEndController

Poplar extends the FEC service interface, the service, the controller and the configuration. The configuration declares exactly two request-scoped beans, and adds its own preferences:

```java
@Configuration
public
class PoplarFrontEndControllerConfiguration
    extends AbstractGraniteFrontEndControllerConfiguration<IPoplarFrontEndControllerService>
{
    @Bean
    @RequestScoped
    @Named("Granite")
    public IPoplarFrontEndControllerService
    frontEndControllerService(
        @Named("FrontEndController")
        Executor                executor,
        ModelMapper             mapper,
        ApplicationRolesManager roles)
    {
        return createService(createContext(mapper,executor,roles));
    }

    @Bean
    @RequestScoped
    @Named("Granite")
    public PoplarFrontEndControllerServiceController
    frontEndControllerServiceController(@Named("Granite") IPoplarFrontEndControllerService service)
    {
        return new PoplarFrontEndControllerServiceController(service);
    }

    @Override
    protected IPoplarFrontEndControllerService
    createService(GraniteFrontEndControllerContext context)
    {
        return new PoplarFrontEndControllerService(context);
    }

    @Override
    protected List<PreferenceDefinition>
    preferenceDefinitions()
    {
        List<PreferenceDefinition> definitions = new ArrayList<>(super.preferenceDefinitions());

        definitions.add(PreferenceDefinition.string("poplar.defaultRegion","EMEA"));
        return definitions;
    }
}
```

`PoplarFrontEndControllerServiceController` is a `@RestController @RequestMapping("${granite.frontendcontroller.service-path}")` subclass of `GraniteFrontEndControllerServiceController<IPoplarFrontEndControllerService>` that adds Poplar's own `@PostMapping` operations.

### 5. Gateway Routes and Authorization

Poplar's Gateway routes its own services and authorizes them by role. Granite's core rules are always registered; anything not matched falls through to `ROLE_ADMIN`.

```java
@Override
protected Builder
configureApplicationRoutes(Builder routes,Environment environment)
{
    return addRoute(routes,"poplar-orders-service","/poplar-orders-service/**","poplar-orders-service.host",environment);
}

@Override
protected ServerHttpSecurity.AuthorizeExchangeSpec
configureApplicationAuthorization(ServerHttpSecurity.AuthorizeExchangeSpec exchanges,Environment environment)
{
    return
        exchanges
            .pathMatchers(HttpMethod.GET,"/poplar-orders-service/orders/**")
                .hasAnyAuthority("ROLE_POPLAR_READER","ROLE_ADMIN","SCOPE_internal");
}
```

In `production`, publish the path in the application's Ingress overlay:

```yaml
patches:
  - target:
      kind: Ingress
      name: poplar-ingress
    patch: |-
      - op: add
        path: /spec/rules/0/http/paths/2
        value:
          path: /poplar-orders-service/orders
          pathType: Prefix
          backend:
            service:
              name: poplar-gateway-servicehost
              port:
                number: 443
```

### 6. Web Application Frame

Poplar builds its own frame from the published components; `MantineProvider` sits above everything:

```tsx
<AuthenticationProvider>
    <PreferencesProvider>
        <BrowserRouter>
            <PoplarHeader />   {/* contains <UserMenu preferencesPath="/preferences" /> */}
            <Routes>
                <Route path="login"          element={<LoginView />} />
                <Route path="login/callback" element={<LoginCallbackView />} />
                <Route path="users"          element={<RequireAuthentication><UsersView /></RequireAuthentication>} />
                <Route path="sessions"       element={<RequireAuthentication><SessionsView /></RequireAuthentication>} />
                <Route path="preferences"    element={<RequireAuthentication><PreferencesView userName={state.userName ?? ""} userRole={state.authorities[0] ?? ""}><PoplarSection /></PreferencesView></RequireAuthentication>} />
            </Routes>
        </BrowserRouter>
    </PreferencesProvider>
</AuthenticationProvider>
```

A preference section reads and saves one declared key; saving is per change:

```tsx
import { usePreference } from "granite.web.account/Preference";

export function PoplarSection()
{
    const [region, setRegion] = usePreference<string>("poplar.defaultRegion");

    return <Select label="Default region" data={["EMEA","AMER","APAC"]} value={region} onChange={value => value && setRegion(value)} />;
}
```

Runtime configuration comes from `window.__GRANITE_CONFIG__` (`apiBaseUrl`, `application`, `cookiePrefix`), served as `config.js`.

### 7. Help Content and the Assistant

Poplar ships its help as Markdown under `content/poplar/` on the Content CommandHost classpath; documents are synchronized at start:

```markdown
---
key: poplar/orders-help
title: Working with Orders
kind: HELP
keywords: orders, planning
---

# Working with Orders

See also [Planning](content:poplar/planning-help).
```

The assistant takes Poplar's own tools and prompt by overriding `agentTools(Environment,Supplier<String>)` and `agentSystemPrompt()` on `GraniteHelpCommandHostConfiguration` (or `GraniteAgentCommandHostConfiguration` when the Agent runs on its own). A tool implements `IAgentTool`; tools that change data return `isMutating() == true`, need the user's approval in the chat, and call services with the user's delegated token.

### 8. API Clients

Admins create Clients in the Clients grid (the secret is shown once). A Client gets a token with client credentials and calls the application paths its roles allow:

```sh
curl -s https://poplar.example/session-command-service/oauth2/token \
  -u "$CLIENT_ID:$CLIENT_SECRET" \
  -d grant_type=client_credentials
# {"access_token":"eyJ...","token_type":"Bearer","expires_in":900}

curl -s https://poplar.example/poplar-orders-service/orders \
  -H "Authorization: Bearer $ACCESS_TOKEN"

curl -s -X POST https://poplar.example/client-command-service/rotate-own-client-secret \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" -d '{}'
```

Client tokens are refused on Granite's own service paths; Granite ships no Client-callable path.

### 9. Your Own Client-Admin Web App

1. Name it: `GRANITE_CLIENT_ADMIN_APPLICATIONS=poplar-clients` for the Session CommandHost and the Gateway.
2. Build its frame from `AuthenticationProvider`, `PreferencesProvider`, `LoginView`, `LoginCallbackView`, `UserMenu`, `OwnedClientsView` and `PreferencesView`, with `application: "poplar-clients"` in its `config.js`.
3. Pass the FEC path and `.env` prefix: `<OwnedClientsView service="frontendcontroller-poplar-service" envPrefix="poplar" />`, and override `getClientApplicationPathPatterns(Environment)` in the Gateway when the path is not `/frontendcontroller-user-service`.
4. Register its Okta callback: `granite.session.okta.redirect-uris.poplar-clients`.
5. Optionally prefix new Client IDs: `granite.client.id-prefix=pc_` on the Client CommandHost.

### 10. Several Applications in One Browser

- One hostname per application, also locally (`granite.localhost`, `poplar.localhost`).
- A cookie prefix per application: `granite.cookies.prefix=POPLAR` on the FEC and the Gateway, and `cookiePrefix` in `config.js`.
- A JWT identity per application: `granite.security.jwt.issuer` / `.audience` on every host and the Gateway, and `granite.session.jwt.issuer` / `.audience` on the Session CommandHost (required in `production`).

### 11. System View and Pod Logs

`SystemView` shows every Frontend, Service and Database of the namespace (discovered from Kubernetes by SystemDescriptor, which runs in the `Granite.System.ServiceHost` pod as ServiceAccount `granite-systemdescriptor` with a read-only Role) with live pod, replica and connection status. Admins tail a pod's log from the toolbar or the row's right-click menu, in floating windows that can be detached to a second monitor. Mount `PodLogProvider` around the routes so detached windows stay open while the user moves between views, and feed the window settings from preferences:

```tsx
import { PodLogProvider, SYSTEM_PREFERENCES, refreshSecondsOf } from "granite.web.systemdescriptor/PodLog";
import { SystemView }                                           from "granite.web.systemdescriptor/System";
import { usePreference }                                        from "granite.web.account/Preference";

export function PoplarSystemView()
{
    const [refreshSeconds] = usePreference<number>(SYSTEM_PREFERENCES.refreshSeconds.key);
    const [rows, saveRows] = usePreference<number>(SYSTEM_PREFERENCES.rows.key);

    return <SystemView refreshSeconds={refreshSecondsOf(refreshSeconds)}
                       logSettings={{ rows }}
                       onLogSettingsChange={change => change.rows !== undefined && void saveRows(change.rows)} />;
}

<PodLogProvider>
    <Routes>
        <Route path="system" element={<RequireAuthentication><PoplarSystemView /></RequireAuthentication>} />
    </Routes>
</PodLogProvider>
```

Any signed-in user sees the System view; Tail Pod Log and Rediscover are `ROLE_ADMIN` only (the Gateway allows `/systemdescriptor-query-service/get-pod-log` to admins only). The System preferences (`granite.systemRefreshSeconds`, `granite.systemLogHistory`, `granite.systemLogRowsMin`/`RowsMax`/`Rows`, `granite.systemLogWidth`, `granite.systemLogPollSeconds`) are declared by Granite's `preferenceDefinitions()`.

### 12. Remembered Sub-Menus

A view with sub-menus opens the one the user chose last. The choice is kept in the user's Session (`granite.subView.<view>`), so it survives a reload and carries over to the next login:

```tsx
import { useSubView } from "granite.web.authentication/Authentication";

const ORDER_VIEWS = ["open","planned","shipped"] as const;

export function OrdersView()
{
    const [selected, select] = useSubView("orders",ORDER_VIEWS,"open");

    return (
        <Tabs value={selected} onChange={value => value && select(value as typeof ORDER_VIEWS[number])}>
            ...
        </Tabs>
    );
}
```

View names match `[a-z][a-zA-Z0-9]{0,31}` and values `[a-z][a-zA-Z0-9-]{0,31}`; an unknown stored value falls back to the default.

### 13. Two-Factor Login

Two-factor login is off by default. Turn it on for the Session and User CommandHosts (the grouped Identity CommandHost) and enable the channel your users' method needs on the Outbox:

```bash
TWO_FACTOR_ENABLED=true            # Identity CommandHost
TWO_FACTOR_EXEMPT_USERS=guest      # optional: accounts that only need their password
OUTBOX_EMAIL_ENABLED=true          # Outbox host; SMTP from MAIL_SMTP_HOST, MAIL_SMTP_PORT, MAIL_SMTP_USER, MAIL_SMTP_PASSWORD
OUTBOX_TEXT_ENABLED=true           # optional: TeleSign from TELESIGN_CUSTOMER_ID, TELESIGN_API_KEY
```

Each user needs a contact in the User `values`: `twoFactorMethod` (`EMAIL` or `TEXT`), `email` or `phone` (E.164). `test` and `production` need the `PendingLogin` table and the `outboxevent.expires` column and index before rollout ([Session Claude.md](Microservices/Granite.Session/Claude.md)).

## Testing

- **CommitStage** (Java): `./gradlew build` runs the unit, MockMvc and Spring context tests of every service.
- **TypeScript**: test projects under `<Group>/Tests/<Component>Test` run Vitest against the component's published package: `yarn run test-granite-web` (web) and `yarn run test-granite` (all).
- **Test suites**: every service builds a `granite-<service>-testsuite` image for the integration and acceptance stages, which are placeholders today.

## Building

### Prerequisites

- Java 23 (Amazon Corretto)
- Node.js 24; Yarn 4.19.0 comes with the repository (`.yarn/releases`, selected by `yarnPath`), so a global Yarn 1 or Corepack is enough. Set the registry once with `yarn config set -H npmRegistryServer https://registry.npmjs.org/` (`yarn run remote-registry-config`)
- Docker (images) and kubectl (deployment)
- Gradle (via the included wrapper)

### Build Commands

```bash
# Build and test all Java components (images are built only when BUILD_IMAGE_TAG is set)
./gradlew build

# Build, publish (snapshot, to Yarn's npmRegistryServer) and test every TypeScript component (Yarn 4, Plug'n'Play)
yarn run test

# Show which built tarballs would be published to npmjs
node publish-npm.js --dry-run

# Build and push every image under one -local tag, then deploy it
Shared/Granite.Kubernetes/scripts/granite-build-images.sh --environment local
Shared/Granite.Kubernetes/scripts/granite-system-deploy.sh local --wait

# Publish the snapshot jars to GitHub Packages (requires credentials)
./gradlew publishToGitHubPackages
```

### Project Structure

```
Granite/
├── Microservices/
│   ├── Granite.User/                 # Users, passwords, values
│   ├── Granite.Session/              # Sessions, login, tokens, JWKS
│   ├── Granite.Client/               # API Clients
│   ├── Granite.Feedback/             # Feedback
│   ├── Granite.Survey/               # Surveys
│   ├── Granite.SystemDescriptor/     # System description and live status
│   ├── Granite.System/               # System host (SystemDescriptor command + query)
│   ├── Granite.Content/              # Help content
│   ├── Granite.Agent/                # Virtual assistant
│   ├── Granite.FrontEndController/   # Web app operations (User and Admin hosts)
│   ├── Granite.Gateway/              # Authentication, authorization, routing
│   └── Granite.Outbox/               # Outbox relay to Kafka
├── Shared/
│   ├── Granite.Foundation/           # Shared Java code (roles, JWT check)
│   └── Granite.Kubernetes/           # Kustomize base, overlays and scripts
├── FrontEnds/
│   └── Granite.Web/                  # React components, AppHost and ClientHost
├── gradle/                           # granite-versions.gradle, granite-image.gradle
├── .github/                          # build-pipeline.yml, image-promotion.yml, Verdaccio config
├── await-published.js                # Waits until a published snapshot is resolvable
├── publish-npm.js                    # Publishes the built tarballs to npmjs
├── granite-promote.sh / .ps1         # Release promotion of jars and npm packages
├── build.gradle                      # Root composite build
├── package.json                      # Root Yarn scripts for the TypeScript builds
└── README.md                         # This file
```

## Contributing

We welcome contributions to Granite! Please follow these guidelines:

1. **Create your feature branch** from `development`
2. **Follow the coding standards** established in the existing codebase
3. **Write tests** for your changes and ensure all existing tests pass
4. **Update documentation** (`CLAUDE.md` and the service docs) as needed for your changes
5. **Submit a pull request** against `development` with a clear description of your changes

### Development Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/SapientiaSystems/Granite.git
   cd Granite
   ```

2. Set `REPOSITORY_USER`, `REPOSITORY_PASSWORD` and `PROPERTIES_ENCRYPTION_KEY`, then build:
   ```bash
   ./gradlew build
   ```

3. Build and test the TypeScript components:
   ```bash
   yarn run test
   ```

### Code Style

- **Formatting**: Allman braces; the access modifier on its own line before `class` and before the method return type; the method name on the line after its return type; a `////` header and footer with the file name in every Java file
- **Interface Naming**: prefix all interfaces with "I" (e.g. `IAgentTool`, `IGraniteFrontEndControllerService`)
- **Method Chaining**: setters return `this` to enable fluent method chaining
- **No Static Inner Classes** in Java
- **TypeScript Array Types**: use `Array<Type>` rather than `Type[]`
- Write unit tests for new functionality; prefer explicit `for` loops and side-effect-free streams

## License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

## Support

For questions, issues, or contributions, please:

1. Check the [Issues](https://github.com/SapientiaSystems/Granite/issues) page for existing questions
2. Create a new issue if your question hasn't been addressed

## Related Projects

- [Strata.Foundation](https://github.com/StrataFrameworkSet/Strata.Foundation) - Foundational components and utilities
- [Strata.Server](https://github.com/StrataFrameworkSet/Strata.Server) - Server-side components and utilities
- [Strata.Client](https://github.com/StrataFrameworkSet/Strata.Client) - Client-side components and utilities
- [Strata.FrontEndController](https://github.com/StrataFrameworkSet/Strata.FrontEndController) - Front-end controller framework
- [Strata.Outbox](https://github.com/StrataFrameworkSet/Strata.Outbox) - Transactional outbox components

---

**Granite** is built on the Strata Framework Set, providing a secure, extensible foundation for multi-service business applications.
