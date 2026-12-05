# Granite.User Microservice

## Overview

Granite.User is a Spring Boot microservice that manages the User entity within the Granite system. The microservice exposes command and query REST APIs for CRUD operations on User entities and emits domain events (UserCreated, UserUpdated, UserDestroyed) as user state changes occur. Events are propagated to external consumers via the Transactional Outbox pattern and Kafka.

## Technology Stack

- **Language**: Java 22 (Amazon Corretto), TypeScript
- **Build**: Gradle (multi-project), Yarn (TypeScript components)
- **Framework**: Spring Boot 3.4, Spring 6.2
- **Persistence**: JPA / Hibernate 6.4, PostgreSQL (production), H2 (testing)
- **Object Mapping**: ModelMapper 3.2
- **Eventing**: Kafka, Transactional Outbox (strata.outbox)
- **Containerization**: Google Jib (OCI images)
- **Testing**: JUnit Jupiter 5
- **Foundation Libraries**: Strata Framework Set (strata.foundation.core, strata.server.core, strata.client.core, strata.outbox.core)

## Project Structure

```
Granite.User/
├── Applications/
│   ├── Granite.User.CommandHost/    # Spring Boot app for command operations
│   └── Granite.User.QueryHost/      # Spring Boot app for query operations
├── Components/
│   ├── Granite.User.Service/        # Shared interfaces, DTOs, and events (Java + TypeScript)
│   ├── Granite.User.Server/         # Server-side implementation (domain, application, platform)
│   └── Granite.User.Client/         # REST client and Kafka event receiver (Java + TypeScript)
├── Tests/
│   ├── Granite.User.ServiceTest/    # Test fixtures for service interfaces
│   ├── Granite.User.ServerTest/     # Server unit/integration tests
│   ├── Granite.User.ClientTest/     # Client integration tests
│   └── Granite.User.TestSuite/      # Aggregated test suite
├── build.gradle                              # Root build with dependency versions
├── settings.gradle                           # Multi-project module declarations
└── package.json                              # Root Yarn workspace for TypeScript builds
```

## Architecture

The microservice follows a strict layered architecture with CQRS (Command Query Responsibility Segregation). Commands and queries are separated into distinct host applications, service interfaces, and controllers.

### Layers (Granite.User.Server)

Each layer is organized into a dedicated Java package:

- **`server.platform`** — Spring REST controllers, Spring configuration, JPA/Hibernate unit-of-work wiring, user event sender implementations. Depends on `server.application` and `server.domain`.
- **`server.application`** — Service implementations (`UserCommandService`, `UserQueryService`), context objects, ModelMapper configuration. Depends on `server.domain`.
- **`server.domain`** — Domain user (`User`), repository interface/implementation, domain event types. No upward dependencies.

### Component Responsibilities

#### Granite.User.Service

The shared contract component. Contains no implementation logic. Defines:

- **Service interfaces**: `IUserCommandService`, `IUserQueryService`
- **Request/Reply DTOs**: `CreateUserRequest`/`Reply`, `CreateUsersRequest`/`Reply`, `UpdateUserRequest`/`Reply`, `MergeUserValuesRequest`/`Reply`, `DestroyUserRequest`/`Reply`, `DestroyUsersRequest`/`Reply`, `FindUsersByKeyRequest`/`Reply`, `FindUsersByKeySetRequest`/`Reply`, `FindAllUsersRequest`/`Reply`
- **Data transfer objects**: `CreateUserData`, `UpdateUserData`, `UserData`
- **Key types**: `UserKey` (single-value lookup key), `UserKeySet` (multi-value lookup key set)
- **Event interfaces**: `IUserEventSender`, `IUserEventReceiver`, `IUserEventListener`
- **TypeScript mirror**: All interfaces and DTOs are also defined in TypeScript under `src/main/typescript/`

#### Granite.User.Server

The server-side implementation:

- **Domain layer** (`server.domain`):
  - `User` — JPA user extending `AbstractEntityAndDomainEventSource`; fires domain events on create/update/destroy
  - `IUserRepository` / `UserRepository` — Repository interface and JPA implementation with `findAllByIdIn`, `findAllByFoo`, `findAllByFooIn` queries
  - Domain events: `UserCreated`, `UserUpdated`, `UserDestroyed` extending `AbstractUserEvent`
  - Observer pattern: `IUserEventObserver`, `IUserEventSource`

- **Application layer** (`server.application`):
  - `UserCommandService` — Implements `IUserCommandService` and `IUserEventObserver`. Provides create, create-batch, update, merge-user-values (put non-null entries, remove null-valued keys, leave other keys and authorities untouched; unknown user fails; publishes `UserUpdated`; two concurrent merges on the same user conflict through optimistic locking, so the second fails and no update is lost), destroy, and destroy-batch operations. Translates domain events into service-level user events via `IUserEventSender`.
  - `UserQueryService` — Implements `IUserQueryService`. Provides find-by-key, find-by-key-set and find-all-users operations. `findAllUsers` returns every user ordered by `userId` ascending.
  - Context objects: `CreateUserContext`, `CreateUsersContext`, `UpdateUserContext`, `DestroyUserContext`, `DestroyUsersContext`, `FindUsersByKeyContext`, `FindUsersByKeySetContext`, `FindAllUsersContext`
  - `MappingModule` — ModelMapper type mappings between User domain objects and User DTOs. `UserData.password` is never the stored hash: the `User → UserData` map converts a non-blank password to the constant `********` and a null or blank one to `null`, so every `UserData`-returning path (create, update, destroy, find, authenticate) is masked. Callers still send plaintext through `CreateUserData`/`UpdateUserData`
  - `ApplicationConfiguration` — Spring `@Configuration` that wires user services with request scope

- **Platform layer** (`server.platform`):
  - `UserCommandServiceController` — Spring `@RestController` exposing command endpoints under `/user-command-service/`
  - `UserQueryServiceController` — Spring `@RestController` exposing query endpoints under `/user-query-service/`
  - Event senders: `OnCommitUserEventSender` (sends after transaction commit), `OutboxEventUserEventSender` (persists to outbox table), `MockUserEventSender` (testing)

- **Configuration layer** (`server.configuration`): modules and host configurations (root `CLAUDE.md`, "Hosts: grouped or individual").
  - `GraniteUserCommandModule` / `GraniteUserQueryModule` — import `ApplicationConfiguration` and `DomainConfiguration` and declare the controller (`userCommandServiceController(ITransactionalUserCommandService)`, `userQueryServiceController(ITransactionalUserQueryService)`), the `userMappingModule()` ModelMapper `Module` and the OpenAPI group (`userCommandOpenApi()`, `userQueryOpenApi()`). Imported by the individual leaves and by the grouped Identity hosts.
  - `GraniteUserCommandHostConfiguration extends GraniteIndividualCommandHostConfiguration` / `GraniteUserQueryHostConfiguration extends GraniteIndividualQueryHostConfiguration` — the individual leaves; they import the module and declare the seams below. The host plumbing (request scope, SecurityContextHolder strategy, EMF, unit of work, JWT check, springdoc) comes from `GraniteHostConfiguration` in Granite.Foundation.Core.
  - `GraniteUserDefaults` — the default seam bodies, shared with `GraniteIdentityCommandHostConfiguration` and `GraniteIdentityQueryHostConfiguration`.
  - `GraniteUserCommandServerConfiguration` / `GraniteUserQueryServerConfiguration` — `@Deprecated` aliases of the two leaves.

#### Granite.User.Client

REST client and event receiver implementations:

- **Request/Reply clients** (Java): `UserCommandServiceClient`, `UserQueryServiceClient` extending `AbstractRestClient`
- **Client interfaces** (Java): `IUserCommandServiceClient`, `IUserQueryServiceClient`
- **Event receiver**: `UserKafkaEventReceiver`, `UserKafkaAvroEventReceiver` — Kafka consumers for User events
- **TypeScript mirror**: `UserCommandServiceClient`, `UserQueryServiceClient` with corresponding interfaces

### Applications

Both hosts are thin subclasses of the individual leaves. They contain no bean definitions of their own. Granite's Kubernetes overlays deploy User inside the grouped Identity hosts instead (`Microservices/Granite.Identity/Claude.md`); these individual hosts stay available for applications that host User on its own.

- **UserCommandHost** — `HostConfiguration extends GraniteUserCommandHostConfiguration`. Listens on port 8083 (QueryHost: 8084).
- **UserQueryHost** — `HostConfiguration extends GraniteUserQueryHostConfiguration`.

`DEPLOY_ENV` defaults to `local`; the only environments are `local`, `development`, `test` and `production`, each with an `application-<env>.properties` that follows `Templates/__System__` (TLS via the `granite-services` bundle). Configuration values come from `SpringConfigurationProvider(environment)`, which loads `application.properties` and `application-<DEPLOY_ENV>.properties`, resolves `${...}` placeholders, and decrypts `ENC(...)`. `spring.jpa.mapping-resources` must include `OutboxEvent.orm.xml` because the default event sender writes to the outbox table.

## Extending Granite.User

Downstream application systems reuse Granite.User by depending on `granite-user-server` and subclassing a host configuration in their own host: `GraniteUserCommandHostConfiguration` / `GraniteUserQueryHostConfiguration` when User runs alone, or `GraniteIdentityCommandHostConfiguration` / `GraniteIdentityQueryHostConfiguration` (`granite-identity-server`) when it runs grouped with Session and Client; the grouped leaves declare the same User seams. A seam is replaced by overriding its `@Bean` method, which must be re-annotated with `@Bean`. Declaring a bean with the same name in a separate configuration does not work, because Spring Boot rejects bean definition overriding.

| Seam | Declared in | Default |
|---|---|---|
| `configuration(Environment)` | Host (`GraniteHostConfiguration`) | `SpringConfigurationProvider(environment).get()` |
| `mapper()` / `configureMapper(ModelMapper)` | Host (`GraniteHostConfiguration`) | registers every `org.modelmapper.Module` bean (the module's `userMappingModule()`); override `configureMapper`, call `super`, then add modules |
| `applicationRoles()` | Command, Query | `new GraniteApplicationRolesManagerSupplier().get()` (Admin, Auditor, User); `applicationRolesStartupLog(ApplicationRolesManager)` logs the catalog role names once at startup. `UserCommandService` rejects non-catalog roles (`unknown role: <name>`; on update only newly added ones) and stores the hierarchy-expanded set |
| `passwordEncoder()` | Command, Query | `BCryptPasswordEncoder(12)` |
| `loginLockoutPolicy(Environment)` | Command, Query | `LoginLockoutPolicy`: `granite.user.lockout.max-attempts` (default 5) failed password attempts lock the account for `granite.user.lockout.duration` (default `PT15M`) |
| `passwordPolicy(Environment)` | Command, Query | `PasswordPolicy`: `granite.user.password.min-length` (default 8, allowed 1..128; the maximum length is 128). Applied on admin create/update and on `change-user-password`; the bootstrap admin (`UserBootstrapper`) is exempt |
| `requestLoggingFilter()` | Host (`GraniteHostConfiguration`) | query string only (payloads and headers would leak passwords and bearer tokens) |
| `userCommandOpenApi()` / `userQueryOpenApi()` | Module | group `User`, the service path; not a seam (the `openApi()` bean is removed) |
| `securityFilterChain(HttpSecurity,JwtDecoder,Environment)` | Host (`GraniteHostConfiguration`) | delegates to `GraniteJwtCheckSecurity.jwtCheckChain(...,REQUIRED,...)`: the only `SecurityFilterChain`, JWT check only (signature, expiry, issuer, audience), stateless, CSRF off, no authority or role path rules. `OPTIONS` and the tokenless paths are open; everything else needs a valid token. Tokenless paths come from the `getTokenlessPathPatterns(Environment)` hook (default `GraniteJwtCheckSecurity.defaultTokenlessPaths`: `${strata.health.base-path}/**`, `/error`, springdoc paths outside `production`) |
| `jwtDecoder(Environment,ObjectProvider<SslBundles>)` | Host (`GraniteHostConfiguration`) | `GraniteJwtDecoderFactory` against `granite.security.jwt.jwk-set-uri` (Session's JWKS), validating `iss`, `aud`, `exp`. The JWKS is fetched through `createJwkSetRestOperations(...)`, which trusts the SSL bundle named by `granite.security.jwt.ssl-bundle` when it is set (`development` uses the `granite-services` truststore) |
| `twoFactorSettings(Environment)` | Command, Query | `TwoFactorSettings` from `granite.two-factor.enabled` and `granite.two-factor.exempt-users` |
| `userEventSender(IOutboxEventRepository)` | Command | `OutboxEventUserEventSender` |
| `userBootstrapper(ObjectProvider<IUserRepository>,ObjectProvider<ISpringUnitOfWorkManager>,PasswordEncoder,Environment,ApplicationRolesManager)` | Command | `UserBootstrapper`: once the context refreshes, creates the user `granite.user.bootstrap.user-name` (BCrypt password from `granite.user.bootstrap.password`, authorities from `granite.user.bootstrap.authorities`) if it does not exist. It never overwrites an existing user and fires no event. Enabled by `granite.user.bootstrap.enabled=true`, which is permitted only in `local`/`development`; startup fails if it is enabled elsewhere. A blank password skips it with a warning |
| `authorityRenamer(ObjectProvider<IUserRepository>,ObjectProvider<ISpringUnitOfWorkManager>,ApplicationRolesManager)` / `legacyAuthorityRenames()` | Command | `AuthorityRenamer`: once the context refreshes, replaces legacy authorities (the interim mixed-case `ROLE_Admin`, `ROLE_Auditor`, `ROLE_User` become `ROLE_ADMIN`, `ROLE_AUDITOR`, `ROLE_USER`) for every user, stores the hierarchy-expanded set, and saves only changed users. Idempotent; logs the count only. Override the protected `legacyAuthorityRenames()` map to change the renames. The renames apply to any stored value with those exact names, so an application role literally named `ROLE_Admin`, `ROLE_User` or `ROLE_Auditor` would be renamed too (override `legacyAuthorityRenames()` to return an empty map in that case). Changed users are saved without firing `UserUpdated`, so no event reaches downstream consumers for the rename |

First login on a fresh `local` or `development` database: the CommandHost files enable the bootstrap user `admin` (`ROLE_USER,ROLE_ADMIN`) with its password taken from the environment variable `GRANITE_BOOTSTRAP_ADMIN_PASSWORD`. Set that variable before starting User CommandHost, then log in as `admin`.

`authenticateUser` (password) pipeline: `lookupUser → checkLockout → checkCredential → recordOutcome`.
- `checkCredential` always runs one BCrypt comparison. Unknown users and users without a password are compared against a cached dummy hash, so response time does not reveal whether a user name exists.
- `recordOutcome` updates `User.failedLoginAttempts` / `lockedUntil` and saves them without firing `UserUpdated`.
- While an account is locked, even the correct password returns `valid=false` with `failureMessage="account locked"`, and the lock is not extended.
- A successful login resets the counters.

`changeUserPassword` (`{userId,currentPassword,newPassword}` → `ChangeUserPasswordReply`) uses the same pipeline with lockout as `authenticateUser`: `lookupUser → checkLockout → checkCredential → recordOutcome`, then the policy check and the update. Failures reply `invalid credentials`, a `PasswordPolicy` message, `new password must differ from the current one` or `Unable to change password`. Admin create/update apply the policy to a supplied password; on update a null, blank or `********` password leaves the stored hash unchanged (the Users grid sends the masked value back), and create without a password is allowed.

Security: User authenticates and validates stored roles against the catalog, but does not authorize requests by path. Every non-public request needs a valid Session-issued access token. Authorization rules belong only to the Gateway chain. `SecurityAutoConfiguration` stays excluded in the host mains: the entry configuration enables web security itself (`@EnableWebSecurity`). The SecurityContextHolder strategy is set in `beanFactoryPostProcessor()`, before any security filter captures it.

Breaking change for downstream applications: the `jwtAuthenticationConverter` bean seam is removed from this host configuration (hosts no longer map authorities, because they do not authorize by role). An application that overrode it fails to compile at the `@Override` and must delete the override; role rules belong in its Gateway (`configureApplicationAuthorization`).

Two-factor authentication (`granite.two-factor.enabled`, default `false`, and `granite.two-factor.exempt-users`, read into the `twoFactorSettings(Environment)` seam, `TwoFactorSettings` from Granite.Foundation): while it is on, create, create-batch, update and update-batch refuse a user who has a password, is not exempt and lacks a valid contact in `values` (`twoFactorMethod` `EMAIL` (default) or `TEXT`, `email`, `phone` in E.164), with the `TwoFactorContact` message as the failure message (for example `email is required for two-factor method EMAIL`); updates are checked before anything changes. `merge-user-values` is not checked. `UserBootstrapper` also takes `granite.user.bootstrap.email`, `.phone` and `.two-factor-method` (`GRANITE_BOOTSTRAP_ADMIN_EMAIL`, `_PHONE`, `_TWO_FACTOR_METHOD` in `local`/`development`) and adds them to an existing bootstrap user when the keys are missing (overridable `bootstrapValues(Environment)`).

Domain extension is done through the `User` values map (`setValue`/`getValue`) together with `User.getRegistry()` (`StringMapperRegistry`), not by subclassing the entity.

`values` on create and update: `CreateUserData.values` (default empty) seeds the new user's map and `UpdateUserData.values` is `null` for unchanged, otherwise it replaces the whole map (an empty map clears it) except that stored entries whose key starts with `preferences.` or `granite.` (`ReservedValueKeys`) are always kept and incoming entries with those prefixes are ignored on update; `merge-user-values` is the writer for reserved keys. Entries with a null value are skipped. `values` is applied explicitly through `User.setValue`; the `CreateUserData → User` type map is explicit and does not map it.

```java
@Configuration
public
class HostConfiguration
    extends GraniteUserCommandHostConfiguration
{
    @Override
    protected ModelMapper
    configureMapper(ModelMapper mapper)
    {
        return super.configureMapper(mapper).registerModule(new RetailMappingModule());
    }
}
```

Plain (non-Boot) Spring contexts, such as `AnnotationConfigApplicationContext` in tests, must supply a Jackson `ObjectMapper` bean because springdoc's `StrataModelResolver` requires one. Boot hosts get it from Jackson auto-configuration.

## Commonly Used Design Patterns

### CQRS (Command Query Responsibility Segregation)

Commands (create, update, destroy) and queries (find) are separated into distinct service interfaces (`IUserCommandService`, `IUserQueryService`), distinct controllers (`UserCommandServiceController`, `UserQueryServiceController`), and distinct host applications (`UserCommandHost`, `UserQueryHost`). This allows independent scaling of command and query workloads.

### Request-Reply

All service operations accept a typed request DTO and return a typed reply DTO. Requests extend `AbstractServiceRequest` (with `requestId`, `timestamp`, headers, cookies). Replies extend `AbstractServiceReply` (with `replyId`, `originatingRequestId`, `success`, `successMessage`, `failureMessage`, `exception`). Each operation has its own request/reply pair (e.g., `CreateUserRequest` → `CreateUserReply`).

### Pipeline (Chain of Responsibility)

All service methods follow an asynchronous pipeline pattern using `CompletionStage`:

```
validate → mapToContext → [operation steps] → buildReply
                                                  ↓ (on failure)
                                             buildReply(exception)
```

Each step receives and returns a typed context object that accumulates state through the pipeline. The pattern ensures consistent validation, error handling, and reply construction across all operations.

### Observer (Domain Events)

The `User` domain object extends `AbstractEntityAndDomainEventSource` and fires domain events (`UserCreated`, `UserUpdated`, `UserDestroyed`) via the observer pattern. The `UserCommandService` implements `IUserEventObserver` and attaches itself to each `User` it retrieves from the repository. When the `User` notifies a state change, the service translates the domain event into a service-level `UserEvent` and dispatches it through `IUserEventSender`.

### Transactional Outbox

Event delivery uses the Transactional Outbox pattern to guarantee at-least-once delivery. `OnCommitUserEventSender` defers sending until the database transaction commits. `OutboxEventUserEventSender` serializes the event into an outbox table within the same transaction as the user state change, and a separate process polls the outbox and publishes to Kafka.

### Repository

`IUserRepository` extends the Strata `IRepository<Long,User>` interface providing standard `findById`, `save`, `delete` operations. The concrete `UserRepository` extends `AbstractRepository` and registers named JPA queries for `findAllByIdIn`, `findAllByFoo`, and `findAllByFooIn`.

### Context Object

Each service pipeline uses a typed context object (e.g., `CreateUserContext`, `DestroyUsersContext`) that carries the request, intermediate User domain objects, and results through the pipeline steps. Context objects use fluent setters and provide convenience getters that delegate to the underlying request.

### Strategy (Event Sending)

The `IUserEventSender` interface has multiple implementations (`MockUserEventSender`, `OnCommitUserEventSender`, `OutboxEventUserEventSender`) that are selected via Spring configuration, allowing the event delivery strategy to be swapped without changing service code.

### Composable Configuration

Spring `@Configuration` classes are composed via `@Import`. `GraniteHostConfiguration` (Granite.Foundation.Core) provides the shared JPA/UnitOfWork, security and springdoc beans; `GraniteUserCommandModule` / `GraniteUserQueryModule` add User's own beans; a leaf (`GraniteUserCommandHostConfiguration`, or the grouped `GraniteIdentityCommandHostConfiguration`) imports the module and declares the seams. `HostConfiguration` at the application level extends a leaf.

## REST Endpoints

### User Command Service (`/user-command-service/`)

| Endpoint | Request | Reply |
|---|---|---|
| `POST /create-user` | `CreateUserRequest` | `CreateUserReply` |
| `POST /create-users` | `CreateUsersRequest` | `CreateUsersReply` |
| `POST /update-user` | `UpdateUserRequest` | `UpdateUserReply` |
| `POST /merge-user-values` | `MergeUserValuesRequest` | `MergeUserValuesReply` |
| `POST /destroy-user` | `DestroyUserRequest` | `DestroyUserReply` |
| `POST /destroy-users` | `DestroyUsersRequest` | `DestroyUsersReply` |
| `POST /change-user-password` | `ChangeUserPasswordRequest` | `ChangeUserPasswordReply` |

### User Query Service (`/user-query-service/`)

| Endpoint | Request | Reply |
|---|---|---|
| `POST /find-users-by-key` | `FindUsersByKeyRequest` | `FindUsersByKeyReply` |
| `POST /find-users-by-keyset` | `FindUsersByKeySetRequest` | `FindUsersByKeySetReply` |
| `POST /find-all-users` | `FindAllUsersRequest` | `FindAllUsersReply` |

## Preferred Coding Style and Idioms

### Interface Naming

All interfaces are prefixed with `I`. Examples: `IUserRepository`, `IUserCommandService`, `IUserEventSender`, `IUserEventObserver`, `IUserCommandServiceClient`.

### Class and Method Formatting

The `class` keyword and the `implements`/`extends` clause each start on their own line. Opening braces are on their own line (Allman style). Method return types are on a separate line from the method name. Example:

```java
//////////////////////////////////////////////////////////////////////////////
// UserData.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.service.requestreply;

import java.io.Serializable;

public
class UserData
    implements Serializable
{
    private Long   userId;
    private String foo;

    public
    UserData()
    {
        userId = null;
        foo = null;
    }

    public UserData
    setUserId(Long id)
    {
        userId = id;
        return this;
    }

    public UserData
    setFoo(String f)
    {
        foo = f;
        return this;
    }

    public Long
    getUserId() { return userId; }

    public String
    getFoo() { return foo; }
}

//////////////////////////////////////////////////////////////////////////////
```

Key formatting rules:

- **File header/footer**: Every Java file begins and ends with a `//////////////////////////////////////////////////////////////////////////////` comment. The second line contains the filename as a comment.
- **`class` on its own line**: The access modifier (`public`) is on one line, and `class ClassName` is on the next line. `extends` and `implements` clauses are indented on subsequent lines.
- **Method return type on its own line**: The access modifier and return type (e.g., `public UserData`) are on one line, and the method name with parameters (e.g., `setFoo(String f)`) is on the next line.
- **Allman brace style**: Opening braces `{` are on their own line for classes, methods, constructors, and control structures.
- **Compact getters**: Simple getters that return a single field use an inline body on the same line as the method name: `getFoo() { return foo; }`.
- **Column alignment**: Related field declarations are column-aligned by type and name (e.g., `private final IUserRepository  repository;` and `private final ModelMapper            mapper;`).
- **Constructor field alignment**: Assignment statements in constructors are column-aligned on the `=` sign.
- **Minimal space after commas**: Method calls and declarations use `(param1,param2)` with no space after commas in most cases, or a single space after commas when it improves readability.

### Fluent Setters and Fluent Methods

All setters return `this` (or the concrete subclass type) to enable method chaining. This applies to request, reply, context, and data classes. When overriding base class setters, the return type is narrowed to the concrete class via a cast:

```java
@Override
public CreateUserReply
setSuccess(boolean success)
{
    return (CreateUserReply)super.setSuccess(success);
}
```

Fluent style is also used for context mutation methods and builder patterns:

```java
return
    new CreateUserReply(context.getRequest())
        .setSuccess(true)
        .setSuccessMessage("User: " + created.getPrimaryId() + " created")
        .setCreatedUser(mapper.map(created,UserData.class));
```

### Singular and Plural Operations

Command operations come in singular and plural variants:
- **Singular**: `createUser`, `updateUser`, `destroyUser` — operate on a single user
- **Plural**: `createUsers`, `destroyUsers` — operate on a batch of user instances with independent success/failure tracking per user

Plural replies include `requested`, `failed`, and `succeeded` collections to report partial success.

### Method Organization

Within a class, methods are grouped by access level: public methods first, then protected, then private. Within each group, methods follow the declaration order of the interface or base class they implement. For service implementations, the order is: public service methods, then `onEvent`/`onException`, then protected pipeline steps (`validate`, `mapToContext`, operation methods, `save`, `buildReply`), then private helper methods.

### Stream vs. Loop Style

Prefer explicit `for` loops for simple iteration. Use streams with `Collectors` for set-difference, mapping, and collecting operations. Never use side effects inside stream `map` or `filter` operations — derive intermediate collections in separate stream pipelines instead.

### Validation

Each pipeline starts with a `validate` step. Use `Objects.requireNonNull` for required fields and throw `IllegalArgumentException` for empty collections.

### TypeScript Array Types

Use `Array<Type>` syntax rather than `Type[]` in all TypeScript code.
