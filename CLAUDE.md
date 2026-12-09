# Granite

Multi-service Spring Boot system (User, Session, Feedback, Survey, Content, Agent, Client, SystemDescriptor, FrontEndController, Gateway, Outbox) with a React web front end. User, Session and Client run together in the grouped Identity hosts, Content, Agent, Feedback and Survey in the grouped Help hosts, and SystemDescriptor (command and query) in the System host (see "Hosts: grouped or individual"). Each service has its own `CLAUDE.md` (`Claude.md` for User, Session, Feedback, Survey, Content, Agent, Client and SystemDescriptor); read it before changing that service.

## Extending Granite

An application (for example Poplar) reuses Granite by extending a host configuration and overriding its seams. Seams are Java overrides of `@Bean` or protected methods on the host configuration classes, because Spring Boot forbids redefining imported bean names.

### Hosts: grouped or individual

Granite's CQRS services can be hosted two ways, and an application picks one per service family. Each host is one flattened Spring context built from the same hierarchy (Granite.Foundation.Core, package `granite.foundation.core.configuration`):

```
GraniteHostConfiguration                          shared host plumbing and base seams
├── GraniteGroupedCommandHostConfiguration
│   └── GraniteIdentityCommandHostConfiguration   User + Session + Client command modules
│   └── GraniteHelpCommandHostConfiguration       Content + Agent + Feedback + Survey command modules
│   └── GraniteSystemServiceHostConfiguration     SystemDescriptor command + query modules (one pod)
├── GraniteGroupedQueryHostConfiguration
│   └── GraniteIdentityQueryHostConfiguration, GraniteHelpQueryHostConfiguration
├── GraniteIndividualCommandHostConfiguration
│   └── Granite<Svc>CommandHostConfiguration      one command module
└── GraniteIndividualQueryHostConfiguration
    └── Granite<Svc>QueryHostConfiguration        one query module
```

- **Grouped hosts** (the default; the only hosts Granite's Kubernetes overlays deploy): `Granite.Identity.CommandHost` (8103) and `Granite.Identity.QueryHost` (8104) host User, Session and Client; `Granite.Help.CommandHost` (8101) and `Granite.Help.QueryHost` (8102) host Content, Agent, Feedback and Survey; `Granite.System.ServiceHost` (8107) hosts SystemDescriptor's command and query modules in one pod (`GraniteSystemServiceHostConfiguration` extends the grouped command base, so the outbox repository is there). Five pods instead of sixteen. See `Microservices/Granite.Identity/Claude.md`, `Microservices/Granite.Help/Claude.md` and `Microservices/Granite.System/Claude.md`.
- **Individual hosts** (still built and supported): `Granite.<Svc>.{CommandHost,QueryHost}` on their own ports, for an application that wants one service per pod.
- **Modules**: every service's beans live in `Granite<Svc>CommandModule` and `Granite<Svc>QueryModule` (controllers, mapping module, OpenAPI group, startup jobs), imported by both kinds of leaf. Modules contribute to the host by type: `org.modelmapper.Module` beans (collected by `mapper()`), `GraniteTokenlessPaths` (added to the tokenless paths) and `ILocalJwkSetSource` (Session's own keys, so a host that contains Session verifies tokens in process when `granite.security.jwt.jwk-set-uri` is empty).
- **Seams live on the leaves** (`Granite<Svc>{Command,Query}HostConfiguration` or `Granite{Identity,Help}{Command,Query}HostConfiguration`). A grouped leaf declares each shared seam once (for example one `applicationRoles()` for User, Session and Client), so an application overrides it once per grouped host. Base seams on `GraniteHostConfiguration`: `configuration(Environment)`, `mapper()`/`configureMapper(ModelMapper)`, `clock()`, `securityFilterChain(HttpSecurity,JwtDecoder,Environment)`, `jwtDecoder(Environment,ObjectProvider<SslBundles>)`, protected `getTokenlessPathPatterns(Environment)`, `createRequestLoggingFilter()` and `createJwkSetRestOperations(ObjectProvider<SslBundles>,Environment)`.
- **Deprecated aliases**: `Granite<Svc>CommandServerConfiguration` and `Granite<Svc>QueryServerConfiguration` still exist and extend the individual leaves, so an application that extended them keeps compiling; move to the `...HostConfiguration` names.
- A grouped host has one persistence unit (`identity-server-domain`, `help-server-domain`, `system-server-domain`) listing every ORM file of the group plus `OutboxEvent.orm.xml`, health at `/health/{startup,readiness,liveness}`, springdoc at `/v3/api-docs` and `/swagger-ui` with one API group per service (the System host has `SystemDescriptor Command` and `SystemDescriptor Query`; a module pair that shares a bean declares it in a configuration both import, so a strict context without bean overriding starts). Service paths (`/user-command-service/...` and so on) are unchanged in both modes.
- Kubernetes: the base keeps the sixteen per-service Services (`granite-user-commandhost`, `granite-session-commandhost`, ...) and points them at the grouped pods, so Gateway routes, `jwk-set-uri`, FrontEndController URLs, TLS SANs and Ingress paths are the same in both modes; `granite-system-deploy` deletes the sixteen individual Deployments and HPAs.

Example: Foo hosts Identity as one pod with its own role catalog and login gate (a grouped override covers User, Session and Client at once):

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
        return new FooApplicationRolesManagerSupplier().get();
    }

    @Override
    protected ILoginGate
    graniteLoginGate(Environment environment,ApplicationRolesManager roles)
    {
        return new FooLoginGate(super.graniteLoginGate(environment,roles));
    }
}
```

`Foo.Identity.QueryHost` extends `GraniteIdentityQueryHostConfiguration` and returns the same catalog from `applicationRoles()`. Copy the grouped host's `application*.properties` (port, persistence unit, ORM files, health base path) from `Granite.Identity.CommandHost`. A Foo that hosts Session alone extends `GraniteSessionCommandHostConfiguration` instead, with the same overrides.

Extension points per service (each class has a `...Module` and an individual and grouped leaf; overrides go on the leaf you extend):

- User: `GraniteUserCommandHostConfiguration`, `GraniteUserQueryHostConfiguration` (`applicationRoles()`, `passwordPolicy(Environment)`, `loginLockoutPolicy(Environment)`, `twoFactorSettings(Environment)`, `userEventSender(IOutboxEventRepository)`, `bootstrapValues(Environment)`, `legacyAuthorityRenames()`) (`Microservices/Granite.User/Claude.md`)
- Session: `GraniteSessionCommandHostConfiguration` (`applicationRoles()`, login gate `graniteLoginGate`/`applicationGates`, Okta, JWT, service-token and client-token issuers, User and Client clients), `GraniteSessionQueryHostConfiguration` (`Microservices/Granite.Session/Claude.md`)
- FrontEndController: `AbstractGraniteFrontEndControllerConfiguration`, `GraniteFrontEndControllerContext`, the protected `cookieNames()` seam (cookie prefix) and the singleton `sessionCookies()` bean built from it at startup, controller recipe (`Microservices/Granite.FrontEndController/CLAUDE.md`); set `granite.frontendcontroller.ssl-bundle` (default `granite-services`) to use the application's own SSL bundle for all downstream FEC clients. Home per host (see "Home: replaced on the UserHost, reused on the AdminHost"): the protected `createHomeView()` of `GraniteFrontEndControllerService` returns the `Home.Current->HomeView` action, built per `getHomeOutput` call
- Feedback: `GraniteFeedbackCommandHostConfiguration`, `GraniteFeedbackQueryHostConfiguration` (`Microservices/Granite.Feedback/Claude.md`); the FEC reaches it through `GraniteHelpServiceClients` (`createHelpServiceClients()`, `createFeedbackCommandClient()`, `createFeedbackQueryClient()`)
- Survey: `GraniteSurveyCommandHostConfiguration`, `GraniteSurveyQueryHostConfiguration` (`Microservices/Granite.Survey/Claude.md`); questions are fixed in `GraniteSurveyQuestions` (Java and TS); the FEC reaches it through `GraniteHelpServiceClients` (`createSurveyCommandClient()`, `createSurveyQueryClient()`)
- Content: `GraniteContentCommandHostConfiguration` (`contentSearchEngine()`, `contentSources()`, `contentEventSender(IOutboxEventRepository)`), `GraniteContentQueryHostConfiguration` (`contentSearchEngine()`) (`Microservices/Granite.Content/Claude.md`). An application ships its help and guides as Markdown under `content/<application>/` on the Content (or Help) CommandHost classpath (front matter `key`, `title`, `kind`, `keywords`, `requiredAuthorities`, `version`; links `[text](content:<key>)`); they are synchronized at start. The FEC reaches it through `GraniteHelpServiceClients` (`createContentQueryClient()`) and passes the caller's verified authorities (`SessionRequestContext.getCallerAuthorities()`, never `SCOPE_*`)
- Agent: `GraniteAgentCommandHostConfiguration` (`agentProvider(Environment)`, `agentTools(Environment,Supplier<String>)`, `agentSystemPrompt()`, `createClientBuilder()`), `GraniteAgentQueryHostConfiguration` (`Microservices/Granite.Agent/Claude.md`). An application adds its own `IAgentTool`s (mutating tools need the user's approval in the chat; tools change data only through services, with the user's delegated token from Session `issue-delegated-token`) and its own system prompt text. The FEC reaches it through `GraniteHelpServiceClients` (`createAgentCommandClient()`, `createAgentQueryClient()`)
- SystemDescriptor: `GraniteSystemDescriptorCommandHostConfiguration`, `GraniteSystemDescriptorQueryHostConfiguration` (no seams of their own) (`Microservices/Granite.SystemDescriptor/Claude.md`). An application names its systems with `granite.systemdescriptor.systems` (default `granite`, for example `poplar,granite`), with optional `infra-systems`, `pgbouncer-apps` and `name-prefixes` overrides for components that do not follow the `<system>-` naming. It discovers the namespace from Kubernetes (fabric8; the System pod runs as ServiceAccount `granite-systemdescriptor` with a read-only Role, including `get` on `pods/log`) and stores one snapshot per namespace; `check-system-status` reports the live state of every Deployment, pod, CloudNativePG instance and pooler. The FEC reaches it through `GraniteHelpServiceClients` (`createSystemDescriptorCommandClient()`, `createSystemDescriptorQueryClient()`) for the Home view's System sub-view (`get-system-output` for any signed-in user, `handle-system-input` Rediscover and TailPodLog for `ROLE_ADMIN`; `get-pod-log` reads a system pod's log)
- Client: `GraniteClientCommandHostConfiguration` (`applicationRoles()`, `clientIdGenerator(Environment)` for the Client ID prefix `granite.client.id-prefix`, `clientEventSender(IOutboxEventRepository)`), `GraniteClientQueryHostConfiguration` (`Microservices/Granite.Client/Claude.md`); the FEC reaches it through `GraniteClientServiceClients` (`createClientServiceClients()`, `createClientCommandClient()`, `createClientQueryClient()`) and Session through the Gateway. Granite provides the mechanism and no Client-callable Granite path: an application grants paths in its Gateway (see "API clients")
- Gateway: `configureApplicationRoutes`, `configureApplicationAuthorization`, `getUsersReaderAuthorities(Environment)`, `getUserHomeOutputAuthorities(Environment)` (who may call the UserHost `get-home-output`; default the users readers; the AdminHost Home stays with the users readers), the overridable `cookieNames(Environment)` `@Bean` (`granite.cookies.prefix`) (`Microservices/Granite.Gateway/CLAUDE.md`)

Breaking changes for downstream applications (grouped hosts):

- `AbstractGranite<Svc>ServerConfiguration` (User, Session, Client, Feedback, Survey, Content, Agent) and each service's `platform.PlatformConfiguration`, `CommandPlatformConfiguration` and `QueryPlatformConfiguration` are removed. Seams that were on the abstract class (for example `applicationRoles()`, `contentSearchEngine()`) are now on each Command and Query leaf: an override on the abstract class must move to both leaves (or to the grouped leaves).
- The `openApi()` bean and `getServicePathPattern()` are removed; each module contributes its own OpenAPI group (`<svc>CommandOpenApi`, `<svc>QueryOpenApi`).
- Session's `jwtDecoder` override signature is now `jwtDecoder(Environment,ObjectProvider<SslBundles>)`; Session's own keys come in automatically through `ILocalJwkSetSource`.
- `getTokenlessPathPatterns(Environment)` is protected on `GraniteHostConfiguration`: overriding it still works, calling it from another class in the service's package no longer compiles.
- An Agent `createClientBuilder()` override applies to the leaf it is declared on: in a grouped deployment override it on `GraniteHelpCommandHostConfiguration`.
- Kubernetes: individual Deployments are gone from Granite's overlays; probes on the grouped pods use `/health/...`. An application overlay that patched `granite-session-commandhost` (or another individual Deployment) must patch `granite-identity-commandhost`, `granite-help-commandhost` or `granite-system-servicehost` instead (the Okta mock patch is now `oauth2-mock/identity-commandhost-okta-patch.yaml`).

Breaking change for downstream applications (admin views on the AdminHost): the default `service` of `UsersView`, `SessionsView`, `ClientsView`, `FeedbackReviewView`, `SurveyReviewView`, `SystemView` and the Home `MetricsView` is now `frontendcontroller-admin-service`. An application that relies on those defaults must deploy and route its FEC AdminHost (Gateway route, Ingress path), or pass `service="frontendcontroller-user-service"`. The user-facing views (authentication, Preferences, the Feedback and Survey forms, Content, Agent) and `OwnedClientsView` stay on `frontendcontroller-user-service`.

### Home: replaced on the UserHost, reused on the AdminHost

The UserHost (`/frontendcontroller-user-service`) serves the application's own users, so an application replaces its `get-home-output` entirely; the AdminHost (`/frontendcontroller-admin-service`) serves Granite's admin views, and an application normally reuses its Home (the metrics dashboard) unchanged. Both keep the same endpoint; no `get-<app>-home-output` is needed.

- FEC UserHost: a configuration extending `GraniteFrontEndControllerConfiguration` overrides `createService(context)` to return a subclass of `GraniteFrontEndControllerService` that overrides `createHomeView()` (dependencies come in through the subclass constructor; `createHomeView()` is called per request, never from the constructor). The output may be a subclass of `HomeOutput` with the application's own fields.
- FEC AdminHost: a configuration extending `GraniteFrontEndControllerConfiguration` that overrides only `applicationRoles()`.
- Gateway: override `getUserHomeOutputAuthorities(Environment)` with the application's roles. Widen it only together with a replaced UserHost Home: Granite's Home shows system-wide metrics.

```java
@Configuration
public
class UserHostFrontEndControllerConfiguration
    extends GraniteFrontEndControllerConfiguration
{
    @Override
    protected IGraniteFrontEndControllerService
    createService(GraniteFrontEndControllerContext context)
    {
        return new PoplarFrontEndControllerService(context,ordersClient());
    }
}

public
class PoplarFrontEndControllerService
    extends GraniteFrontEndControllerService
{
    @Override
    protected IOutputAction<GetHomeOutputRequest,HomeOutput>
    createHomeView()
    {
        return new PoplarHomeView(ordersClient,getContext().getSessionRequestContext());
    }
}
```

Help on the UserHost is extended with content, not code: Markdown under `content/<application>/` (see the Content extension point) and the Agent's tools and system prompt.

### Role catalog

- `ApplicationRolesManager` (Foundation) is the role catalog; each application supplies its own, Granite's comes from `GraniteApplicationRolesManagerSupplier` (`ROLE_ADMIN`, `ROLE_CLIENT_ADMIN`, `ROLE_AUDITOR`, `ROLE_USER`).
- An application provides ONE catalog, an `ApplicationRolesManager` (for example via your own `Supplier<ApplicationRolesManager>` in its Foundation library, as `new GraniteApplicationRolesManagerSupplier().get()` is for Granite), and returns it from the `applicationRoles()` override on all four hosts that use the catalog: User, Session, FrontEndController and Client. Each of those hosts logs the catalog's role names (names only) once at startup (`applicationRolesStartupLog`), so a host left on a different catalog is visible in the logs.
- Granite core owns two roles, `ROLE_ADMIN` and `ROLE_CLIENT_ADMIN` (label `ClientAdmin`, present in every catalog); neither implies an application role nor is implied by one. Breaking change for downstream applications: an application that copies Granite's catalog roles into its own catalog must skip both core roles, because `ApplicationRolesManager` rejects them as reserved names (`<name> is reserved`). `ROLE_CLIENT_ADMIN` lets a User sign in to ClientHost only (see "Web applications"). `ROLE_AUDITOR` and `ROLE_USER` belong to the Granite application catalog.
- Role names are `ROLE_` plus UPPER_SNAKE (`ROLE_[A-Z0-9_]+`, enforced by `ApplicationRolesManager`). Stored authority sets are always closed under the role hierarchy (the expanded set is stored).
- Renames, applied once at User startup by `AuthorityRenamer`: `ROLE_Admin` to `ROLE_ADMIN`, `ROLE_Auditor` to `ROLE_AUDITOR`, `ROLE_User` to `ROLE_USER` (the interim mixed-case names become uppercase).
- Login methods: `granite.session.login.password.enabled` (default `true`) and `granite.session.login.okta.enabled` (default `false`) switch the two methods; set each on the Session CommandHost and on the FrontEndController (the FEC LoginView shows only the enabled methods), through the environment variables `PASSWORD_ENABLED` and `OKTA_ENABLED` (`local`, `production`; `development` and `test` use the `_DEVELOPMENT`/`_TEST` variants; optional `granite-secrets` entries in the deploy scripts). At least one must be enabled: with both off, the Session CommandHost and the FEC hosts fail to start (`at least one login method must be enabled: ...`). With password login off, Session refuses PASSWORD login (`Password login is not available`); ACCESS_TOKEN is unaffected. Change Password (`Session.Current->ChangePassword->ChangePasswordView`, any signed-in role, ClientHost included) needs the current password, is refused when password login is off or the user has no password (`SessionOutput.passwordSet`), and closes the user's other open sessions (`PASSWORD_CHANGED`). `granite.user.password.min-length` (User hosts, default 8, 1..128, max length 128) is the password policy for admin create/update and Change Password; the bootstrap admin is exempt.
- Request authorization rules (which caller may reach which path) live only in the Gateway chain. Outside it, Session gates login (default: the user must hold at least one catalog role; `granite.session.login.required-authorities` overrides with an explicit list) and User rejects stored roles outside the catalog.
- Gateway core rules (Preferences operations `authenticated()` for any signed-in caller, users readers, Granite admin-only paths, application hook, `/**` → `ROLE_ADMIN`) are always registered; `granite.gateway.authorization.role-rules.enabled` only makes the Granite application grant `ROLE_AUDITOR` reader access.

### Preferences

- Preferences are stored per user under `values["preferences.<key>"]` and always act on the caller's own user. Granite declares `granite.theme` (`light|dark`, default `dark`) and the System view settings, all ranged NUMBERs edited in the Preferences page's System section: `granite.systemRefreshSeconds` (0..300, default 15, 0 = off; every user) and, for admins, the Tail Pod Log window's `granite.systemLogHistory` (100..10000, default 5000 lines kept), `granite.systemLogRowsMin`/`RowsMax` (slider range, defaults 10/100), `granite.systemLogRows` (displayed rows, default 30) and `granite.systemLogWidth` (default 880 px), both saved when the slider or resize grip is released, and `granite.systemLogPollSeconds` (1..30, default 2). Value keys prefixed `preferences.` or `granite.` are reserved: admin create/update never changes them and the Users screen shows them read-only.
- Server side: an application overrides `preferenceDefinitions()` on its FrontEndController configuration, calls `super.preferenceDefinitions()` and adds `PreferenceDefinition` entries (STRING, BOOLEAN, NUMBER, optionally ranged with `number(key,default,min,max)`, or ENUM) with its own namespaced keys, for example `poplar.defaultRegion`. Undeclared keys, wrong types and numbers outside the range are rejected on save.
- Web side: write a section component that reads and saves with `usePreference("poplar.defaultRegion")` and pass it as a child of `<PreferencesView>`. Saving is per change. `PreferencesProvider` (Granite.Web.Account) needs `MantineProvider` (it drives the colour scheme) and `AuthenticationProvider` above it.

### UI building blocks

Import from the published subpaths. The web components take `@mantine/core`, `@mantine/hooks`, `react`, `react-dom` and `react-router-dom` as peer dependencies, so the application declares them itself and provides the single copy every component shares (one `MantineProvider` and router context):

- `granite.web.authentication/Authentication`: `AuthenticationProvider`, `RequireAuthentication`, `useAuthentication` (including `createFrontEndClient`), `AuthenticationContext`, `hasAuthority`, `canEdit`, `useSubView(view, sections, fallback)` (`[selected, select]`: a view's remembered sub-menu, stored in the Session's `values` as `granite.subView.<view>` through the FEC `Session.Current->SelectSubView->SessionView` and Session `merge-session-values`, `SCOPE_internal` only; it follows the session to the next login like every session value, and Granite's Home and Help views use it)
- `granite.web.authentication/Login`: `LoginView`, `LoginCallbackView`, `LoginForm`, `ReauthenticationDialog` (rendered by `AuthenticationProvider`), `ChangePasswordDialog({ opened, onClose })` (current and new password; `useAuthentication().changePassword`), `UserMenu({ preferencesPath?, loginPath = "/login", items?, className?, style? })` (adds Change Password after Login/Logout and before Preferences when password login is enabled and the user has a password)
- `granite.web.user/Users`: `UsersView({ service?, height = "calc(100vh - var(--app-header-height, 0px))", className?, style? })`, default service `frontendcontroller-admin-service`; authorities are edited as a pick list of the role catalog with hierarchy cascade
- `granite.web.feedback/Feedback`: `FeedbackView({ service?, className?, style? })`, the Help view's Provide Feedback form (any signed-in user; per-type fields; thank-you screen). `granite.web.feedback/Review`: `FeedbackReviewView({ service?, height?, className?, style? })`, the admin grid (default service `frontendcontroller-admin-service`) (readers view; `ROLE_ADMIN` edits status `NEW`/`SENT`/`RECEIVED` and notes, then Save)
- `granite.web.content/Search`: `ContentSearchView({ service?, initialKey?, className?, style? })`, the Help view's Search Help (own back/forward and search box; topics from `get-content-output`, search and open through `handle-content-input`). `granite.web.content/Markdown`: `MarkdownView({ source, onNavigate?, ... })` and `parseMarkdown` (headings, paragraphs, lists, code, emphasis, `content:` links; no raw HTML)
- `granite.web.agent/Chat`: `AgentChatView({ service?, className?, style? })`, the Help view's Chat With Virtual Assistant (latest conversation from `get-agent-output`, Send/Approve/Decline through `handle-agent-input`, a New conversation button, assistant replies rendered with `MarkdownView`)
- `granite.web.survey/Survey`: `SurveyView({ service?, onDismiss?, className?, style? })`, the Help view's Take Survey form (any signed-in user; questions from the FEC output, falling back to `GRANITE_SURVEY_QUESTIONS`; thank-you screen whose Dismiss calls `onDismiss`). `granite.web.survey/Review`: `SurveyReviewView({ service?, height?, className?, style? })`, the admin grid (default service `frontendcontroller-admin-service`) (one column per question, per-question averages in the toolbar; readers view; `ROLE_ADMIN` edits status and notes, then Save)
- `granite.web.systemdescriptor/System`: `SystemView({ service?, refreshSeconds = 15, logSettings?, onLogSettingsChange?, className?, style? })`, the Home view's System sub-view (default service `frontendcontroller-admin-service`) (any signed-in user): an AG Grid tree of Frontends, Services and Databases (one row per Deployment with the logical services it hosts, min/max/current pods and status; pods, database instances with replication lag, and connection counts as child rows), refreshed every `refreshSeconds` while the page is visible; the commands sit left-aligned after the title: **Tail Pod Log** (`ROLE_ADMIN`; for the selected pod or database instance row, or from the row's right-click menu), Refresh, and Rediscover (`ROLE_ADMIN`). Tail Pod Log opens a floating, draggable and resizable window per pod (title: owner and pod) that can **Detach** into its own browser window (for example on a second monitor; closing it or Attach puts it back) and polls the log every `pollSeconds`, with wrapped messages, a rows slider (`rowsMin`..`rowsMax` visible lines), scroll-back over `history` lines, search with highlighted matches and Next/Previous (Enter/Shift+Enter), auto-follow that pauses when scrolled up, a container picker and a Previous (before restart) switch. `granite.web.systemdescriptor/View` exports `SystemGrid` and the pure row helpers (`buildSystemRows`, `isPodRow`, `visibleRows`, ...); `granite.web.systemdescriptor/PodLog` exports `PodLogWindow`, its helpers and `PodLogProvider`: mount it around the routes inside `AuthenticationProvider` (Granite's `MenuBar` does) so detached log windows stay open while the user moves to other views (in-app windows close with the System view); without it, `SystemView` keeps its windows itself and they all close with the view
- `granite.web.session/Sessions`: `SessionsView({ service?, height = "calc(100vh - var(--app-header-height, 0px))", className?, style? })`, default service `frontendcontroller-admin-service`; read-only grid of open sessions (switch to include closed ones) with user names and a values detail row; `ROLE_ADMIN` can end selected sessions (closed as `ADMIN`), never the caller's own. Readers are the Gateway's `getUsersReaderAuthorities` on `get-sessions-output`; `handle-sessions-input` is admin-only
- `granite.web.client/Clients`: `ClientsView({ service?, height = "calc(100vh - var(--app-header-height, 0px))", className?, style?, envPrefix = "granite" })`, default service `frontendcontroller-admin-service`; the admin grid of API Clients (readers view; `ROLE_ADMIN` adds, edits, deletes and rotates; rows are read-only until Add or Edit, and Save or Undo ends editing, as in the Users grid; one new Client per Save; a new or rotated secret is shown once in a dialog with Copy and Download `.env` buttons; the file holds `<envPrefix>-client-name`, `<envPrefix>-client-id` and `<envPrefix>-client-secret`, and `envPrefix` may contain only letters, digits, `.`, `_` and `-`). `granite.web.client/Owned`: `OwnedClientsView({ service?, height = "calc(100vh - var(--app-header-height, 0px))", className?, style?, envPrefix = "granite" })`, the caller's own Clients, read-only with Rotate Secret as the only action (used by ClientHost; any `ROLE_CLIENT_ADMIN` or admin caller). A `service` other than `frontendcontroller-user-service` also needs the Gateway `getClientApplicationPathPatterns(Environment)` override (see "Your own client-admin web app")
- `granite.web.account/Preference`: `PreferencesProvider`, `PreferencesView({ userName, userRole, children })`, `usePreference`

An application frame (providers, its own header, routes); `MantineProvider` sits above everything:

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

`UsersView` and `UserMenu` are self-contained (inline layout and colours from the Mantine theme, no AppHost CSS needed); they keep the `view-container`, `view-toolbar` and `app-bar-user-menu` class names as hooks and accept `className` and `style` to adapt them. Runtime configuration is `window.__GRANITE_CONFIG__.apiBaseUrl` (served as `config.js`). In a route component derive the Preferences props with `const { state } = useAuthentication();`, `userName={state.userName ?? ""}` and a role label from `state.authorities` (for example the first entry or a join).

`Granite.Web.Navigator` (`MenuBar`, Home, Help, Account) is Granite's own frame; an application builds its own instead of reusing it. Yarn build order: authentication, user, client, session, feedback, survey, content, agent, systemdescriptor, account, navigator.

### Web applications

- Two web applications share one Granite backend: `granite` (`Granite.Web.AppHost`, the default) and `client` (`Granite.Web.ClientHost`, image `granite-web-clienthost`, dev port 5174, only the owned-Clients view at `/clients`, under a Clients tab). Each names itself in `window.__GRANITE_CONFIG__.application` (`config.js`; ClientHost's `config.js.template` sets `application: "client"`, default `granite`) and `granite.web.authentication` sends it with the password login and the Okta start.
- Sessions are bound to that application (`granite.session.applications`, default `granite` plus the client-admin applications, so `granite,client`; unknown names fail the login; `Session` and `OktaLoginTransaction` carry `application`, the session JWT claim `app`). The client-admin applications are named once in `granite.client.admin-applications` (default `client`), read by both Session (`clientAdminApplications(Environment)`) and the Gateway (`getClientApplicationNames(Environment)`); set it in both hosts' configuration, or once as the environment variable `GRANITE_CLIENT_ADMIN_APPLICATIONS`. The login gate is per application: `granite` keeps the catalog rule but `ROLE_CLIENT_ADMIN` never qualifies, so a User holding only that role cannot sign in to AppHost; a client-admin application always requires `ROLE_CLIENT_ADMIN` (and `granite.session.login.applications.<app>.required-authorities` when set). The Gateway lets a session of a client-admin application reach only `getClientApplicationPathPatterns` (the FEC `get-owned-clients-output`, `handle-owned-client-secret-input`, `get-preferences-output` and `handle-preferences-input` on the User host, plus the current-session inputs); tokens without `app` count as `granite`.
- Okta redirect URIs are per application: `granite.session.okta.redirect-uris.<app>` (`granite` falls back to `granite.session.okta.redirect-uri`), reused at completion from the transaction. Register the ClientHost callback `https://client.<app host>/login/callback` in the Okta application. Environment variables for `granite.session.okta.redirect-uris.client`: `OKTA_REDIRECT_URI_CLIENT` (production), `OKTA_REDIRECT_URI_CLIENT_DEVELOPMENT`, `OKTA_REDIRECT_URI_CLIENT_TEST` (optional entries of `granite-secrets` in the deploy scripts); `local` uses `http://localhost:5174/login/callback`, and the in-cluster oauth2-mock overlay sets `GRANITE_SESSION_OKTA_REDIRECTURIS_CLIENT` to `https://client.granite.localhost/login/callback`.
- ClientHost lives on its own host name next to the application: `client.granite.localhost`, `client.granite-dev.__domain__`, `client.granite-test.__domain__`, `client.granite.__domain__` (second Ingress rule: the FEC User paths go to the Gateway, `/` to `granite-web-clienthost`). Build and image scripts from `FrontEnds/Granite.Web`: `build-granite-web-clienthost` (also part of `build-applications` and `build`), `containerize-granite-web-clienthost`, `push-granite-web-clienthost`; the root `containerize-granite-web` and `push-granite-web` run AppHost then ClientHost. Never run containerize or push without approval.

### Your own client-admin web app

An application (for example Poplar) gives its ClientAdmins their own web app the same way Granite does with ClientHost:

1. Name it: `granite.client.admin-applications=poplar-clients` on the Session CommandHost and the Gateway (or `GRANITE_CLIENT_ADMIN_APPLICATIONS=poplar-clients` for both). Session then knows the name, requires `ROLE_CLIENT_ADMIN` for it, and the Gateway confines its sessions. Granite's own `client` is no longer a client-admin application unless it is in the list.
2. Build the frame from the published pieces (`AuthenticationProvider`, `PreferencesProvider`, `LoginView`, `LoginCallbackView`, `UserMenu`, `OwnedClientsView`, `PreferencesView`), as ClientHost does, and set `application: "poplar-clients"` in its `config.js`.
3. Pass the application's own FEC path and `.env` prefix to the view: `<OwnedClientsView service="frontendcontroller-poplar-service" envPrefix="poplar" />`. When the FEC path is not `/frontendcontroller-user-service`, override `getClientApplicationPathPatterns(Environment)` in the application's Gateway with the same four operations on its own path.
4. Register its Okta callback: `granite.session.okta.redirect-uris.poplar-clients`.
5. Optionally give new Client IDs the application's prefix: `granite.client.id-prefix=pc_` on the Client CommandHost.

### Okta properties (Session)

- `granite.session.okta.role-assignment`: `ON_CREATE` (default) or `EVERY_LOGIN`.
- `granite.session.okta.unmapped-groups`: `DEFAULT_ROLE` (default) or `REFUSE`.
- `granite.session.okta.authorities-source` is removed.

### Two-factor authentication

Off by default. When `granite.two-factor.enabled=true` (environment variables `TWO_FACTOR_ENABLED` / `_DEVELOPMENT` / `_TEST`; set it on the Session CommandHost and the User CommandHost alike), every password login needs a one-time code after the correct password. Okta logins, ACCESS_TOKEN re-login, refresh and API client tokens are unaffected.

- Contact, per user, in the User `values` map (plain keys, edited by admins in the Users grid): `twoFactorMethod` (`EMAIL` or `TEXT`, default `EMAIL`), `email`, `phone` (E.164, for example `+15551234567`). While two-factor is on, User create and update refuse a password user without the contact the method needs (`TwoFactorContact`, Granite.Foundation). Existing users are not migrated: one without a valid contact is refused at login with `Two-factor authentication is not set up for this account`. The bootstrap user takes `GRANITE_BOOTSTRAP_ADMIN_EMAIL`, `_PHONE` and `_TWO_FACTOR_METHOD` (`granite.user.bootstrap.email`, `.phone`, `.two-factor-method`; added to an existing bootstrap user when missing).
- Exempt accounts: `granite.two-factor.exempt-users` (`TWO_FACTOR_EXEMPT_USERS` / `_DEVELOPMENT` / `_TEST`, comma-separated user names, for example `guest`) on both hosts. An exempt account always needs its password; it only skips the code and needs no contact.
- Flow: Session `login` (PASSWORD) verifies the password and the login gate as before, then, unless the user is exempt, stores a `PendingLogin` (hashed transaction id, HMAC of a 6-digit `SecureRandom` code keyed by the transaction id, device, application, attempts, expiry `granite.two-factor.code-lifetime`, default `PT5M`), sends the code through the Strata outbox senders (`IEmailMessage` / `ITextMessage` rows) and replies `codeRequired` with the transaction id and a masked destination. The FEC sets `__Host-<PREFIX>_PENDING` (HttpOnly, `SameSite=Strict`) and returns status `CODE_REQUIRED` with `codeDestination`; the web `LoginForm` asks for the code and sends `Session.New->VerifyLoginCode->LoginView` (`loginCode`, public at the Gateway). Session `verify-login-code` (`SCOPE_internal` at the Gateway) checks device, expiry and the code (constant time); a wrong code counts an attempt (`granite.two-factor.max-attempts`, default 5, then the login starts over); the correct code is single use and creates the session. One pending login per user; the purge job removes expired ones. Codes, transaction ids and destinations are never logged.
- Delivery: the Outbox host sends the code when `granite.outbox.notifications.email.enabled` (`OUTBOX_EMAIL_ENABLED`) and/or `granite.outbox.notifications.text.enabled` (`OUTBOX_TEXT_ENABLED`) is on, through Strata's `JavaMailMessageSender` (SMTP: `MAIL_SMTP_HOST`, `MAIL_SMTP_PORT`, `MAIL_SMTP_USER`, `MAIL_SMTP_PASSWORD`) and `TeleSignMessageSender` (`TELESIGN_CUSTOMER_ID`, `TELESIGN_API_KEY`), all optional `granite-secrets` entries. Enable the channel your users' methods need before turning two-factor on.
- Delivery speed: the Outbox polls codes in its own `notification` lane (Strata.Outbox 1.1.0), so Kafka-bound events never delay them, and each code row expires with the code (`granite.two-factor.code-lifetime`) and is then deleted unsent.
- Schema: `PendingLogin` is a new Session table, and the shared `OutboxEvent` table gains the nullable `expires` column and the index `idx_outboxevent_status_eventtype_created` (`ALTER TABLE outboxevent ADD COLUMN expires TIMESTAMP(6) WITH TIME ZONE;` and `CREATE INDEX idx_outboxevent_status_eventtype_created ON outboxevent (status, eventtype, created);`); apply its DDL (`Microservices/Granite.Session/Claude.md`) in `test` and `production` before rollout.

## Versioning and Release

| | Development snapshot | Release |
|---|---|---|
| Maven jars | `X.Y.0-SNAPSHOT` (e.g. `2.0.0-SNAPSHOT`) | `X.Y.0` (e.g. `1.1.0`) |
| npm packages | `X.Y.0-snapshot.<timestamp>`, dist-tag `snapshot-X.Y.0` | `X.Y.0-release.<timestamp>`, dist-tags `release-X.Y.0` and `latest` |
| Docker images | `<version>-<yyyyMMddHHmmss>-local` (developer) or `-dev` (pipeline), e.g. `2.0.0-SNAPSHOT-20261125120000-dev` | promoted by retag to `-test` and `-prod` (same digest) |

Images follow `Shared/Granite.Kubernetes/IMAGE-TAGGING.md`: one tag for all 37 images of a build, no `latest`, builds produce only `-local`/`-dev`, and `granite-image-tags` promotes `-dev` to `-test` to `-prod`.

- The version is set once by `major`/`minor`/`patch` in `gradle/granite-versions.gradle`, applied by the root build and every included build (`system_version`). The same file pins the Strata versions (`strata_*_version`, currently `1.0.0`, and `1.1.0` for Strata.Outbox). The npm version base is set by `increment-snapshot` (`npm-prerelease-timestamp -v X.Y.0`) and the `snapshot-X.Y.0` publish tag in each TypeScript component.
- npm dependency specs are dist-tags: Strata packages use `release-X.Y.0` (`strata.foundation.core`, `strata.client.core`, `strata.frontendcontroller.service`/`.client` at `release-1.0.0`), Granite packages use `snapshot-X.Y.0`. Each component's `build-init` (and each host's `dev-init`, each web test's `build-init`) refreshes them with `yarn up -R "granite.*" "strata.*"`, which re-resolves the locked versions without touching `package.json`. Never run `yarn add`, `yarn upgrade`, `yarn upgrade --pattern` or plain `yarn up` on `granite.*` or `strata.*` packages: they write version numbers over the dist-tags. Components publish with `npm pack` and `npm publish --tag snapshot-X.Y.0` to Yarn's registry (`npmRegistryServer` in `~/.yarnrc.yml`; switch with `local-registry-config` / `remote-registry-config`, which run `yarn config set -H npmRegistryServer <url>`), and every `build-granite-<x>` script waits with `await-published.js --registry "$(yarn config get npmRegistryServer)"` until the snapshot it just published is visible before the next component builds; on Verdaccio that is immediate, on npmjs it takes up to the 300 s CDN cache. `publish-npm.js` publishes the built `.build/dist/*.tgz` tarballs to npmjs in dependency order (`--dry-run` first; skips versions already there; refuses a tarball older than the current `snapshot-X.Y.0`).
- The TypeScript build uses Yarn 4.19.0 with Plug'n'Play (`nodeLinker: pnp`): the binary is committed as `.yarn/releases/yarn-4.19.0.cjs` and selected by `yarnPath` in the root `.yarnrc.yml` (root `package.json` `packageManager: yarn@4.19.0`), so a global Yarn 1 or Corepack hands off to it. The root, each group root (`Microservices/Granite.<Svc>`, `FrontEnds/Granite.Web`), each component, host and test is its own Yarn project; parent scripts create the child's `yarn.lock` (`node -e "fs.appendFileSync('yarn.lock','')"`) and run `yarn install` before `yarn run` in it, because Yarn 4 runs scripts only in an installed project. Only the root `yarn.lock` is committed. The root `.yarnrc.yml` sets `npmMinimalAgeGate: 0` (fresh snapshots install at once), `enableScripts`, `approvedGitRepositories`, `enableImmutableInstalls: false` and `unsafeHttpWhitelist: [localhost]`, and `packageExtensions` for undeclared dependencies of published packages (`strata.frontendcontroller.client@release-1.0.0` imports `@js-joda/core` and `guid-typescript` without declaring them). Under PnP a package loads only what its own `package.json` declares: declare every import in both a component's `package.json` and its `src/main/typescript/package.json`. Vite and Vitest keep their cache in `.yarn/vite` (`cacheDir`). Run one build at a time per working tree: a concurrent `deep-clean` deletes `.pnp.cjs` files another build uses.
- `.github/workflows/build-pipeline.yml` runs on `development` and `release-*` (pull requests build and test only, Java and TypeScript, and publish nothing). Its stages are:
  - **prepare-build-tag**: computes `BUILD_IMAGE_TAG` = `<version>-<yyyyMMddHHmmss>-dev` from `gradle/granite-versions.gradle` (full version, e.g. `2.0.0-SNAPSHOT`)
  - **java-commit-stage** and **typescript-commit-stage**, in parallel: the Gradle build and tests push every host and TestSuite image (tagged by `gradle/granite-image.gradle` from `BUILD_IMAGE_TAG`); the TypeScript job starts a throwaway Verdaccio in the runner (`.github/verdaccio/config.yaml`: `granite.*` local only, everything else proxied from npmjs), and `yarn run test` (the root `build`) builds every TypeScript component and both hosts against it (also for pull requests; it does not run the test projects, which run locally with `yarn run test-granite`); then, except for pull requests, `containerize-granite-web` and `push-granite-web` build and push `granite-web-apphost` and `granite-web-clienthost` the same way (`FrontEnds/Granite.Web/docker-image.js`), and `publish-npm.js` publishes the built tarballs to npmjs (secret `NODE_AUTH_TOKEN`), so a failed TypeScript build publishes nothing
  - **java-integration-stage** and **java-acceptance-stage**: placeholders
  - **deploy-stage**: publishes the snapshot jars to GitHub Packages (`./gradlew publishToGitHubPackages`)
  - **cleanup-failed-build**: on failure, deletes that build's `-dev` images (`granite-image-tags.sh delete`)
- `.github/workflows/image-promotion.yml` (manual, inputs `candidate_tag` and `target`) retags `-dev` to `-test` or `-test` to `-prod`; then set `IMAGE_TAG` in the `test` or `production` overlay and commit it.
- Locally, `./gradlew build` and `./gradlew jib` skip Jib, and `containerize-granite-web` and `push-granite-web` skip the web images, unless `BUILD_IMAGE_TAG` is set to `<version>-<yyyyMMddHHmmss>-<local|dev>`. Build all images locally with `Shared/Granite.Kubernetes/scripts/granite-build-images` (writes `.build/image-tag`) and deploy with `granite-system-deploy local`.
- A release is made on a `release-X.Y` branch:
  - merge `development` into `release-X.Y` and let the pipeline publish its snapshot
  - promote that snapshot with `granite-promote.ps1` / `granite-promote.sh` (run with `-DryRun` / `--dry-run` first): jars are republished as `X.Y.0` and npm packages get their `strata.*` and `granite.*` dependencies pinned to exact release versions; images are not touched by `granite-promote` (use `granite-image-tags promote`)
  - tag the commit `vX.Y.0`
  - move `development` to the next minor version (`gradle/granite-versions.gradle`, `increment-snapshot`, publish tags and `snapshot-*` specs)

## TypeScript tests

- Layout mirrors Java: `<Group>/Tests/<Component>Test/src/test/typescript/<Subject>Test.ts(x)` (for example `FrontEnds/Granite.Web/Tests/Granite.Web.AuthenticationTest`). The same convention applies to microservice TypeScript components when they get tests; the only microservice TypeScript test project today is `Granite.FrontEndController.ServiceTest`, which has no tests yet and is not wired into `test-granite`.
- A test project is private and never published. It depends on the component's published package (dist-tag `snapshot-2.0.0`) and imports its public subpaths (for example `granite.web.authentication/Authentication`), never the component's source. Test projects run vitest without type-checking (no `tsc`).
- Root scripts: `yarn run test-granite-web` (web test projects) and `yarn run test-granite` (every TypeScript test project). Each publishes the component to yarn's registry first (the component's existing `publish-package`), then runs its test project.

## Security split and call routing

- The Gateway performs all authentication and every role/path authorization (`ROLE_*`, `SCOPE_internal`). Service hosts (User, Session, FrontEndController, Outbox) have exactly one `SecurityFilterChain`, `GraniteJwtCheckSecurity.jwtCheckChain` from Granite.Foundation: signature (Session JWKS), expiry, issuer and audience only, stateless, no `hasAuthority`/`hasRole`/role path rules.
- Modes: `REQUIRED` (User, Session, Outbox; Outbox through `GraniteOutboxSecurityConfiguration`): a request without a valid bearer is rejected except on the tokenless paths. `OPTIONAL` (FEC): a bearer, if present, must be valid; anonymous requests pass because the Gateway already authorized them, and the caller comes from the verified `Jwt`. The FEC Users and Preferences views refuse (a `not authenticated` failure output, no User call) when there is no verified caller, and the Users self-delete guard uses the verified caller id, never the payload `userId`; the FEC has no role rules.
- Tokenless paths per host (`getTokenlessPathPatterns(Environment)`, default `GraniteJwtCheckSecurity.defaultTokenlessPaths`: `OPTIONS`, health, `/error`, and outside `production` the springdoc paths): Session Command adds `login`, `refresh`, `resolve-session`, `issue-service-token`, `oauth2/token` and `/.well-known/jwks.json` (contributed by `GraniteSessionCommandModule` as `GraniteTokenlessPaths`, so they are tokenless on the Identity CommandHost too, and only those paths); User, Session Query and Outbox add none; the FEC needs no list of its own beyond the default because it runs in `OPTIONAL` mode.
- JWT identity: in `production`, `granite.security.jwt.issuer` and `granite.security.jwt.audience` (every host and the Gateway) and `granite.session.jwt.issuer` and `granite.session.jwt.audience` (Session Command) must be set explicitly or startup fails; give each application its own values so tokens cannot be replayed across applications. Outside `production` the defaults `granite-session` / `granite-services` apply.
- Breaking change for downstream applications: the `jwtAuthenticationConverter` bean seams on the User and Session hosts are removed. An application that overrode them no longer compiles (the `@Override` fails) and must delete the override; hosts do not authorize by role, so a role-mapping converter has no place there. Move any such rule to `configureApplicationAuthorization` in its Gateway.
- Breaking change for downstream applications (several applications in one browser): the Gateway seams `securityWebFilterChain(...)` and `createCsrfTokenRepository(GraniteCookieNames)` gained a `GraniteCookieNames` parameter, so overrides must adopt the new signatures. The `SessionCookies` static methods and constants are removed (use an instance built from `GraniteCookieNames`), as are `DeviceCookieWebFilter.DEVICE_COOKIE` and `SessionCookieWebFilter.SESSION_COOKIE` (use the configured names), and the TypeScript `CSRF_COOKIE` export (cookie names now carry the `granite.cookies.prefix`). `LogoutReply` and `SessionOutput` no longer have `endSessionUrl` (Java and TypeScript), `IOktaClient.buildEndSessionUrl` is removed, and the `granite.session.okta.post-logout-redirect-uri` property is no longer read: logout is application-level only and never ends the Okta session.

| Call | Route |
|---|---|
| Browser to services | Gateway |
| FEC to User Query/Command and Session Command/Query | Gateway (`https://granite-gateway-servicehost:443`), FEC service token |
| Session to User (including `change-user-password`) | Gateway, Session service token (`ServiceTokenProvider`) |
| Session to Client Command `verify-client-credentials` | Gateway, Session service token (`granite.client-command-service.host`) |
| API client (token request, calls with the token) | Gateway only (`/session-command-service/oauth2/token`, then application paths) |
| Gateway to Session `resolve-session` and revocation check (Session Query `find-sessions-by-key`) | direct (the Gateway's own calls) |
| Gateway and hosts to Session JWKS | direct |
| Session to Okta; services to Kafka | direct (not Gateway traffic) |
| Services to PostgreSQL | `local`/`development`: CloudNativePG Poolers, `granite-db-rw-<env>` (writer) for the command hosts, the System host, Outbox and the Identity/User/Session/Client query hosts, `granite-db-ro-<env>` (replicas) for the Help/Content/Agent/Feedback/Survey query hosts and the individual SystemDescriptor QueryHost; `test`/`production`: `granite-pgbouncer` (transaction pooling, 100 server connections), or the managed writer (`DB_HOST`) and reader (`DB_READER_HOST`) endpoints (see "Writer and reader") |

Public Gateway paths in `production`: health, `issue-service-token` and `/session-command-service/oauth2/token` (both rate limited), the static app and the public FEC `LoginView` inputs. Session `login` and `refresh` are public only outside `production`; in `production` they require `SCOPE_internal` like every other User, Session and Outbox path, so only the FEC (which sends its service token on every Session call) reaches them, and browser login keeps going through the FEC.

Production Ingress: the `production` overlay removes `/user-command-service`, `/user-query-service`, `/session-command-service`, `/session-query-service`, `/feedback-command-service`, `/feedback-query-service`, `/survey-command-service`, `/survey-query-service`, `/content-command-service`, `/content-query-service`, `/agent-command-service`, `/agent-query-service`, `/client-command-service`, `/client-query-service`, `/systemdescriptor-command-service`, `/systemdescriptor-query-service` and `/outbox-service` from `granite-ingress` (JSON-patch `test` + `remove`), then adds two `Exact` paths to the Gateway on the application host, `/session-command-service/oauth2/token` and `/client-command-service/rotate-own-client-secret`, so only the FEC paths, those two, `/gateway-service` and the web app are published (the `client.<app host>` rule publishes only the FEC User paths and ClientHost); `development`, `local` and `test` keep them. The FEC reaches those services through the in-cluster Gateway service.

### Service tokens

- Session's own calls to User use `ServiceTokenProvider` (`sub` starting with `service:`).
- The Agent uses client credentials too (client `granite-agent`, Secret `granite-agent-service-client` with `secret` and `secret-sha256`, generated by the deploy scripts like the FEC's; `AGENT_SERVICE_CLIENT_SECRET` on the Agent CommandHost, `AGENT_SERVICE_CLIENT_SECRET_SHA256` on the Session CommandHost; in Kubernetes these are the `granite-help-commandhost` and `granite-identity-commandhost` pods). Session registers it with `granite.session.service-clients.granite-agent.delegation=true`, which also lets it call Session Command `issue-delegated-token` (`{clientId, clientSecret, sessionId, userId}` → a token for that user's open session, at most 5 minutes and never past the session's expiry, `sub` = user, `jti` = session, the session's authorities without `SCOPE_*`, claim `act` = `{sub: granite-agent}`). The Gateway allows `issue-delegated-token` only to `SCOPE_internal` in every environment. The Claude API key comes from the optional Secret `granite-agent-claude-api` (`ANTHROPIC_API_KEY`, created by the deploy scripts only when `ANTHROPIC_API_KEY` is set in their environment; never generated or logged).
- The FEC uses client credentials: Session Command `POST /session-command-service/issue-service-token` (tokenless at Session, public and rate limited at the Gateway) returns a token with `sub` = client id and `authorities` = `[SCOPE_internal]`, valid 1 hour at most. `SCOPE_internal` is defined once as `GraniteAuthorities.SCOPE_INTERNAL` (Granite.Foundation). Session never mints a `SCOPE_*` authority into a session token, even when the user record holds one. The FEC reads `FEC_SERVICE_CLIENT_SECRET`; Session registers the client with `FEC_SERVICE_CLIENT_SECRET_SHA256` (SHA-256 of the same secret, hex or base64). Both come from the Kubernetes Secret `granite-fec-service-client`, which the deploy scripts generate. The hash is unsalted, so the secret must be high-entropy random data (at least 32 random bytes, base64-encoded), never a password. An empty secret is refused. Secrets and tokens are never logged.
- Rate limit: the Gateway limits `issue-service-token` per remote socket address (`granite.gateway.issue-service-token.rate-limit.requests`, `.window`, `.max-clients`). Deployment invariant: the Gateway must not be exposed directly to untrusted clients and must not trust forwarded headers. Behind a proxy every caller shares the proxy address, and when the tracked-address map is full a new address is refused, so a flood of distinct addresses can lock out the FEC's token issuance (the FEC then falls back to its cached token until it expires). After a failed issue the FEC waits 5 s (`ServiceTokenSource.FAILURE_BACKOFF`) before asking again; meanwhile calls use the still-valid cached token or fail at once.

### API clients

An API client is a `Client` record (Granite.Client) with a `clientId` (a prefix, `gc_` unless `granite.client.id-prefix` sets another, plus 32 lowercase base32 characters), a secret and catalog roles. Admins create Clients in the Clients grid (the secret is shown once); a `ROLE_CLIENT_ADMIN` owner rotates the secret of an owned Client in ClientHost. Authorities are catalog roles only, never `ROLE_ADMIN`, never `SCOPE_*`. Secrets are stored as SHA-256 only and never logged.

- Token endpoint: `POST /session-command-service/oauth2/token` (tokenless at Session, public at the Gateway in every environment, `application/x-www-form-urlencoded`). `grant_type=client_credentials`, credentials either as `Authorization: Basic base64(client_id:client_secret)` or as the form fields `client_id` and `client_secret`, not both; `scope` is ignored. Any query string is rejected with 400 `invalid_request`. Success is 200 `{"access_token","token_type":"Bearer","expires_in"}` with `Cache-Control: no-store` and `Pragma: no-cache`. Errors are JSON `{"error"}`: `invalid_request` 400, `unsupported_grant_type` 400, `invalid_client` 401 (with `WWW-Authenticate: Basic realm="granite"`, for every credential failure: unknown, disabled, expired or wrong secret), `temporarily_unavailable` 503 (Client service unreachable or slower than `granite.session.client-token.verify-timeout`, default `PT5S`).
- Token: `sub` = `client:<clientId>`, the Client's authorities, random `jti`, the session `iss`/`aud`, no session record, lifetime `granite.session.client-token.lifetime` (default `PT15M`; startup fails above `PT1H`). The Gateway skips the revocation lookup for `client:` subjects.
- Rate limit: two Gateway limiters guard the token endpoint, both 429 over the limit and both in memory per Gateway instance. (1) Per remote socket address (`granite.gateway.client-token.rate-limit.requests` default 600, `.window` `PT1M`, `.max-clients` 10000), forwarded headers untrusted, with the same deployment invariant as `issue-service-token`. Behind the production Ingress (ingress-nginx) all callers share one remote address, so this is a global ceiling, not a per-caller limit. (2) Per client_id (`granite.gateway.client-token.per-client-rate-limit.requests` default 10, `.window` `PT1M`, `.max-clients` 10000), keyed on the client_id of the Basic header or the `client_id` form field; requests with no parsable client_id share one `unknown` key. It isolates clients from each other. Client ids and secrets are never logged.
- What a Client may reach: the Gateway refuses Client tokens (403, in every environment) on `/frontendcontroller-*/**`, `/user-*-service/**`, `/session-*-service/**`, `/client-*-service/**`, `/systemdescriptor-*-service/**` and `/outbox-service/**` (overridable `getClientDeniedPathPatterns(Environment)`), except `POST /client-command-service/rotate-own-client-secret`, which needs `ROLE_CLIENT_ADMIN` among the Client's authorities. Everywhere else the existing rules apply. In `production` Granite's own service paths are `SCOPE_internal` only, so a Client reaches only the application paths that the application's Gateway authorizes for its roles in `configureApplicationAuthorization` and publishes in its production Ingress overlay. Granite ships no Client-callable path.
- Rotation: a Client rotates its own secret with `POST /client-command-service/rotate-own-client-secret` (empty JSON body; the Client comes from the token `sub`). The reply carries `clientId` and the new `clientSecret`; `secretExpiresAt` is unchanged, the old secret stops working at once and tokens already issued live until they expire. An expired secret cannot get a token, so rotate before `secretExpiresAt` (an admin or owner can rotate afterwards in the UI).

```sh
curl -s https://granite.example/session-command-service/oauth2/token \
  -u "$CLIENT_ID:$CLIENT_SECRET" \
  -d grant_type=client_credentials
# {"access_token":"eyJ...","token_type":"Bearer","expires_in":900}

curl -s https://granite.example/poplar-orders-service/orders \
  -H "Authorization: Bearer $ACCESS_TOKEN"

curl -s -X POST https://granite.example/client-command-service/rotate-own-client-secret \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" -d '{}'
# {"success":true,"clientId":"gc_...","clientSecret":"..."}
```

Example only, not part of Granite: an application (here with a hypothetical `/poplar-orders-service`) authorizes a path for a role in its Gateway and publishes it in its production overlay. A Client holding `ROLE_POPLAR_READER` can then call it with its token.

```java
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

A path that matches a denied pattern (for example one under `/user-*-service/`) stays closed to Clients whatever the rule says, and the application's own route must exist in its Gateway (`configureApplicationRoutes`).

## Several applications in one browser

Several Granite-derived applications (Granite, Poplar, ...) can run in one browser with Okta single sign-on and separate application sessions.

- One hostname per application, local development included (`granite.localhost`, `poplar.localhost`; never plain `localhost` with different ports, and never several applications under paths of one host). Cookies are host-scoped, so a shared host would make the applications overwrite each other's cookies.
- Cookie names come from `granite.cookies.prefix` (default `GRANITE`, `[A-Z0-9_]+`, startup fails otherwise), read by the FrontEndController, the Gateway and the web app (`window.__GRANITE_CONFIG__.cookiePrefix`, `COOKIE_PREFIX`): `__Host-<PREFIX>_SID` (session handle), `__Host-<PREFIX>_DID` (device), `__Host-<PREFIX>_LOGIN` (Okta login transaction) and `__Host-<PREFIX>-XSRF-TOKEN`. All are `Secure`, `Path=/` and have no `Domain`. The `__Host-` prefix makes the browser refuse such a cookie when another subdomain tosses it or when it carries a `Domain`. Give each application its own prefix (for example `POPLAR`) so they are easy to tell apart in the dev tools. Every component of one application must use the same prefix, or login fails silently. Users log in once after the rollout, because the old names are ignored.
- Logout is application-level only: it closes the application session and clears its cookies, and never ends the Okta session, so a following Okta login is silent. There is no setting for a global Okta logout.
- Each application sets its own JWT issuer and audience, for example Poplar `poplar-session` / `poplar-services`, so a token cannot be replayed against another application; the properties and the production requirement are under "Security split and call routing".
- Accepted limit: an Okta logout or session end elsewhere does not propagate to application sessions. They end at their own expiry or logout, so the exposure is bounded by the session lifetime. Back-channel logout can be revisited if Okta Universal Logout becomes available.

Rationale and alternatives: `docs/design/2026-10-30-multi-application-browser-analysis.md`.

## Database

Every service (User, Session, Outbox and the services added after them) shares one PostgreSQL database per environment (`granite-db-local`, `granite-db-dev`, `granite-db-test`, `granite-db-prod`) and reaches it through a pooler, never directly: `local` and `development` through the CloudNativePG Poolers (see "CloudNativePG"), `test` and `production` through the environment's PgBouncer. Every host's `spring.datasource.url` is `jdbc:postgresql://${DB_HOST:<writer>}:${DB_PORT:5432}/<database>?prepareThreshold=0` (Help-side query hosts: `${DB_READER_HOST:...}`, see "Writer and reader"), with `test-user`/`test-password` in `local` and `${DB_USERNAME}`/`${DB_PASSWORD}` elsewhere.

Schema: the `*.orm.xml` mapping files (Jakarta ORM 3.1, with Strata's `OutboxEvent.orm.xml`) are the definitive DDL for tables, columns, unique constraints and indexes (`<index>` in `<table>`); the repository holds no SQL scripts. `ddl-auto=update` (`local`, `development`) creates missing tables, columns and indexes; `validate` (`test`, `production`) checks tables and columns but not indexes, so create new ones before rollout. Breaking change for downstream applications: the `schemaInitializer(EntityManagerFactory)` bean seam of the Session and Identity hosts (and Session's `schema.sql`) is removed; delete an override of it. The non-unique indexes:

```sql
CREATE INDEX IF NOT EXISTS ix_session_user_id                      ON Session (userId);
CREATE INDEX IF NOT EXISTS ix_session_user_id_device_id            ON Session (userId, deviceId);
CREATE INDEX IF NOT EXISTS ix_session_previous_refresh_token_hash  ON Session (previousRefreshTokenHash);
CREATE INDEX IF NOT EXISTS ix_session_device_id                    ON Session (deviceId);
CREATE INDEX IF NOT EXISTS ix_session_expires                      ON Session (expires);
CREATE INDEX IF NOT EXISTS ix_oktalogintransaction_expires         ON OktaLoginTransaction (expires);
CREATE INDEX IF NOT EXISTS ix_pendinglogin_userid                  ON PendingLogin (userId);
CREATE INDEX IF NOT EXISTS ix_pendinglogin_expires                 ON PendingLogin (expires);
CREATE INDEX IF NOT EXISTS ix_agentconversation_userid             ON AgentConversation (userId);
CREATE INDEX IF NOT EXISTS ix_contentdocument_source               ON ContentDocument (source);
CREATE INDEX IF NOT EXISTS idx_outboxevent_status_eventtype_created ON OutboxEvent (status, eventType, created);
```

### Writer and reader

Granite is correct whether or not the reader gives read-your-writes (CloudNativePG with `synchronous_commit=on`, Azure Database for PostgreSQL Flexible Server read replicas and Aurora PostgreSQL readers all replicate asynchronously from the reader's point of view):

- The User, Session and Client query hosts (and the grouped `Granite.Identity.QueryHost`) read the **writer** in every environment. Their reads follow writes made by another component an instant earlier: the Gateway's revocation lookup right after login, the FEC `get-session-output`, Session Command's user lookups at login, refresh and Okta login, Preferences. Reading the writer keeps them exact; the cost is that identity reads do not scale out across replicas (scale the writer instead).
- The Help-side query hosts (Help, Content, Agent, Feedback, Survey, and the individual SystemDescriptor QueryHost) read the **reader**. A Help grid may show pre-save data for the replication lag after a save; nothing depends on it. The System host has one datasource, the writer.
- The Gateway caches a session as revoked only when Session reports it closed or expired; a session that is not found (a lagging reader) is rejected for that request and looked up again on the next one.
- Environment variables: `DB_HOST` is the writer endpoint for the command hosts, the Outbox and the Identity-side query hosts; `DB_READER_HOST` is the reader endpoint for the Help-side query hosts (`test`/`production` fall back to `DB_HOST`). Azure Flexible Server: `DB_HOST` = the primary server, `DB_READER_HOST` = a read replica (or its virtual endpoint). Aurora: `DB_HOST` = the cluster (writer) endpoint, `DB_READER_HOST` = the reader endpoint.
- Writer cache: in CloudNativePG every instance gets the same `postgresql.parameters` (any replica can be promoted), so the writer has the same `shared_buffers` as the readers. Commit latency is dominated by the WAL flush and the synchronous round trip, not the cache (measured locally with pgbench, 4 clients: `synchronous_commit` `off` 1.9 ms, `local` 14 ms, `on` 18-20 ms, `remote_apply` 18 ms); the cache serves the reads inside write transactions and the Identity reads. On Azure or Aurora size the writer for its working set (hot rows, indexes, Identity reads), not as a fixed fraction of the readers.

PgBouncer (`Shared/Granite.Kubernetes/pgbouncer/<env>`, Deployment and Service `granite-pgbouncer` on port 5432, image `edoburu/pgbouncer:v1.26.1-p0`) runs in transaction pooling mode with at most 100 server connections to PostgreSQL (`DEFAULT_POOL_SIZE` and `MAX_DB_CONNECTIONS` 100, `MAX_CLIENT_CONN` 1000), so the Hikari pools of every host and replica share those 100. Its upstream is `host.docker.internal` (`local`), `granite-db-dev`, `granite-db-test` or `granite-db-prod`, port 5432. Locally the overlay pins `host.docker.internal` to Docker Desktop's host address `192.168.65.254` with `hostAliases`, because PgBouncer's own resolver (libevent evdns) fails intermittently against the cluster DNS (`DNS lookup failed: host.docker.internal: result=-4`, then `server login has been failing`); update the address if Docker Desktop ever changes it. Its credentials come from the Secret `granite-pgbouncer` (`DB_USER`, `DB_PASSWORD`), which `granite-system-deploy` creates from `DB_USERNAME`/`DB_PASSWORD` (required outside `local`; `local` falls back to `test-user`/`test-password`) before it applies and waits for PgBouncer, ahead of the Granite hosts. Transaction pooling means no session state: `prepareThreshold=0` turns off pgjdbc's server-side prepared statements, and code must not use `LISTEN`/`NOTIFY`, advisory locks or session `SET`s. A change-capture (Debezium) outbox would need its own direct replication connection. PgBouncer is labelled `system: granite-infra`, so the deploy scripts' restart and wait loops over `system=granite` skip it (they restart it themselves). Because the outbox tables live in that one database, the single Outbox host relays every service's events. `test` and `production` use `ddl-auto=validate` (no migration tool), so new tables must exist before rollout. Outbox reads Kafka settings from `KAFKA_BOOTSTRAP_SERVERS`, `KAFKA_SECURITY_PROTOCOL` (default `SASL_SSL`), `KAFKA_API_KEY`, `KAFKA_API_SECRET`, `KAFKA_SCHEMA_REGISTRY_URL`, `KAFKA_SCHEMA_REGISTRY_API_KEY` and `KAFKA_SCHEMA_REGISTRY_API_SECRET` outside `local` (optional entries of `granite-secrets` in the deploy scripts). Locally it uses the cp-all-in-one Kafka (`C:ToolsConfluentcp-all-in-one`) at `host.docker.internal:9094`, a broker listener that advertises `host.docker.internal` (the `localhost:9092` listener advertises `localhost`, which inside a pod is the pod itself), and the Schema Registry at `http://host.docker.internal:8081`, the same way PgBouncer reaches the local PostgreSQL. Its topic names, `granite.<entity>event.avro.<env>` (`local`, `dev`, `test`, `prod`), are set per profile by `granite.outbox.topics.<entity>event` in `application-<profile>.properties`.

### CloudNativePG (local and development)

`local` and `development` run the database in the cluster as a CloudNativePG cluster (`Shared/Granite.Kubernetes/database/{base,local,development}`); `test` and `production` keep PgBouncer until they get a `database/<env>` overlay (or use a managed service, see "Writer and reader").

- Cluster `granite-db` (CloudNativePG operator 1.30.2 in `cnpg-system`, PostgreSQL `ghcr.io/cloudnative-pg/postgresql:17.11`): 3 instances, one primary and two hot-standby replicas, labelled `system: granite-infra`. `local`: 1Gi memory and a 2Gi `hostpath` volume each; `development`: 2Gi and 10Gi.
- Replication: `synchronous: {method: any, number: 1, dataDurability: preferred}` with `synchronous_commit = on`. A commit returns once one of the two replicas has flushed it (no committed transaction is lost on failover) without waiting for it to be applied, so the replicas lag by milliseconds and the services must not rely on read-your-writes (they don't, see "Writer and reader"). With both replicas down the primary keeps accepting writes (`preferred`).
- Anti-affinity: instances and Pooler pods prefer different zones (`topology.kubernetes.io/zone`); `development` requires it for the instances (three zones). docker-desktop has one node, so locally everything still schedules.
- Restarts: `smartShutdownTimeout` 15 s (a deleted replica is back in about 20 s instead of 3 minutes); updates are rolled out replica first and end with a switchover (`primaryUpdateStrategy: unsupervised`, `primaryUpdateMethod: switchover`). Measured locally: deleting a replica keeps every write and read working (one commit took 1.8 s); a switchover interrupts writes for about 3 s.
- Read cache: `shared_buffers` 512MB and `effective_cache_size` 768MB locally (1536MB in development), `pg_prewarm` with `autoprewarm`, so every instance is warm again after a restart; `hot_standby_feedback` is on.
- Poolers (PgBouncer, transaction mode, 2 pods each, `default_pool_size` 100, `max_client_conn` 1000, `server_login_retry` 1 s): `granite-db-rw-<env>` to the primary, used by the command hosts, the Outbox and the Identity-side query hosts; `granite-db-ro-<env>` to the replicas, used by the Help-side query hosts. PgBouncer caches a failed server login for `server_login_retry` (default 15 s); during a switchover the new primary refuses one login, so the 1 s retry keeps the write gap at about 3 s instead of 11 s. Database `granite-db-<env>`, owner from Secret `granite-db-app` (created by `granite-system-deploy` from `DB_USERNAME`/`DB_PASSWORD`, `local` default `test-user`/`test-password`).
- Query hosts run `ddl-auto=none` in `local`: the command hosts own the schema.
- Backups: the Barman Cloud plugin 0.16.0 (`cnpg-system`, needs cert-manager) archives WAL continuously and `ScheduledBackup granite-db-daily` takes a base backup at 03:00 every day (and once when it is created) to `ObjectStore granite-db-backup`, credentials in Secret `granite-backup-s3`. `local`: SeaweedFS 4.56 S3 (`granite-backup-s3`, 5Gi `hostpath`; MinIO no longer publishes images), keys generated once by the deploy script, retention 7 days. `development`: S3 bucket `__backup_bucket__` (replace the placeholder), keys from `BACKUP_ACCESS_KEY_ID`/`BACKUP_SECRET_ACCESS_KEY`, retention 14 days; for Azure Blob replace `destinationPath`/`s3Credentials` with an `https://<account>.blob.core.windows.net/<container>/granite-dev/` path and `azureCredentials`. Take an extra backup with a `Backup` (`method: plugin`, `pluginConfiguration.name: barman-cloud.cloudnative-pg.io`). Restore into a new cluster with `bootstrap.recovery.source` pointing to an `externalClusters` entry that uses the plugin (`plugin.name: barman-cloud.cloudnative-pg.io`, `parameters.barmanObjectName: granite-db-backup`, `serverName: granite-db`), then point the Poolers at it. Adding the plugin to an existing cluster restarts its instances; a `ScheduledBackup` created before that restart has its immediate backup fail with "requested plugin is not available" (the next scheduled one succeeds).
- Monitoring: `monitoring/<env>` holds PodMonitors for the instances and Poolers and `PrometheusRule granite-db` (instance down or missing, fewer than 2 or no streaming replicas, replication lag over 30 s, WAL archiving failing or stalled, no base backup in 36 h, connections above 80 % of `max_connections`); the deploy script applies it wherever the Prometheus operator is installed. `local`: the script installs kube-prometheus-stack 94.5.0 (namespace `monitoring`, values `monitoring/local/kube-prometheus-stack-values.yaml`, Alertmanager off) and the CloudNativePG Grafana dashboard; Grafana is at `http://localhost:3000` (user and password in Secret `monitoring/granite-grafana-admin`); Prometheus is not published (the Confluent stack uses 9090), reach it with `kubectl -n monitoring port-forward svc/kube-prometheus-stack-prometheus 9091:9090`.
- External tools (pgAdmin, hosts run from the IDE, `local` only): the LoadBalancer Services `granite-db-rw-external` (`localhost:5432`, the primary) and `granite-db-ro-external` (`localhost:5433`, a replica) in `database/local/granite-db-external.yml` select the instances by `cnpg.io/instanceRole`, not the Poolers, so they follow a failover. Docker Desktop publishes a LoadBalancer Service's ports on `localhost` only when the Service is created: a port added to an existing Service (for example ingress-nginx TCP services) is never published, so change a port by deleting and re-applying the Service. IDE runs set `DB_HOST=localhost` and `DB_PORT=5432` (command and Identity-side query hosts) or `5433` (Help-side query hosts). `localhost:5432` needs the host PostgreSQL stopped.
- Bootstrap: when the cluster is first created it imports the database from the previous one (`bootstrap.initdb.import`, type `microservice`, Secret `granite-db-import`): `local` from the host PostgreSQL at `192.168.65.254:5432`, `development` from the existing `granite-db-dev` server as `__db_username__` (replace the placeholder). Recreating the cluster later imports again, so the source must be running (or restore a backup instead). If it is not, the import Job fails until its backoff limit; start the source and delete the Job (`kubectl -n <namespace> delete job granite-db-1-import`), and the operator starts a new one.
- `granite-system-deploy local|development` refuses a `database/<env>` overlay that still contains `__placeholder__` values, then installs the operator and the Barman Cloud plugin, creates the Secrets, applies the cluster, waits for it and the Poolers, removes the old `granite-pgbouncer` and applies the monitoring. The first `development` deploy after this change switches development from PgBouncer to CloudNativePG. `granite-system-clean` refuses to delete a namespace that holds `granite-db` unless `--include-database` (`-IncludeDatabase`) is given.

## Kubernetes network policies

- Each environment runs in its own namespace: `granite-local`, `granite-dev`, `granite-test`, `granite-prod` (top-level `namespace:` in each overlay; `scripts/granite-environment` maps environments to namespaces and checks the kubectl context: `local` needs `docker-desktop`, `development` needs `GRANITE_DEVELOPMENT_CONTEXT`). The shared namespace `granite` is legacy.
- No overlay deploys a NetworkPolicy; they were removed because kindnet enforced them unreliably. Every pod in the namespace can reach every service port, so routing through the Gateway is a convention backed only by the hosts' JWT check, not by the network. The tokenless Session Command endpoints (resolve-session, login, refresh, issue-service-token) are reachable from any pod in the cluster.
