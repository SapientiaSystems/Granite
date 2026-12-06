# Granite.Outbox Microservice

## Overview

Granite.Outbox is a Spring Boot microservice responsible for consuming domain events from the Transactional Outbox tables of other Granite microservices and publishing them to Kafka using Avro serialization. It acts as the event relay — polling outbox records written by command-side services and forwarding them as Kafka messages for downstream consumers. The Outbox microservice does not expose REST APIs or manage its own domain entities.

## Technology Stack

- **Language**: Java 23 (Amazon Corretto)
- **Build**: Gradle (multi-project)
- **Framework**: Spring Boot 3.4, Spring 6.2
- **Eventing**: Kafka, Avro serialization (strata.foundation.kafka, strata.outbox)
- **Testing**: JUnit Jupiter 5
- **Foundation Libraries**: Strata Framework Set (strata.outbox.server, strata.foundation.kafka)

## Project Structure

```
Granite.Outbox/
├── Applications/
│   └── Granite.Outbox.ServiceHost/     # Spring Boot application that hosts the outbox processor
├── Components/
│   └── Granite.Outbox.Server/          # Kafka event sender implementations
├── Tests/
│   └── Granite.Outbox.ServerTest/      # Server tests
├── build.gradle                         # Root build with dependency versions
└── settings.gradle                      # Multi-project module declarations
```

## Architecture

The Outbox microservice follows a simplified architecture focused on event relay. There are no REST controllers, no CQRS split, and no domain model. The microservice's role is to bridge the Transactional Outbox pattern with Kafka event delivery.

### Component Responsibilities

#### Granite.Outbox.Server

Contains Kafka event sender implementations for each entity type in the Granite system:

- **`server.user`**:
  - `KafkaAvroUserEventSender` — Extends `AbstractKafkaAvroEventSender<UserEvent>` and implements `IUserEventSender`. Serializes `UserEvent` instances to Avro format and publishes them to a configured Kafka topic. Uses the event's `sourceId` as the Kafka partition key to ensure ordering per entity.
- **`server.feedback`**: `KafkaAvroFeedbackEventSender` and `FeedbackEventOutboxEventReceiver`, the same pattern for `FeedbackEvent` (Granite.Feedback), topic `granite.feedbackevent.avro.<env>`.
- **`server.survey`**: `KafkaAvroSurveyEventSender` and `SurveyEventOutboxEventReceiver` for `SurveyEvent` (Granite.Survey), topic `granite.surveyevent.avro.<env>`.
- **`server.content`**: `KafkaAvroContentEventSender` and `ContentEventOutboxEventReceiver` for `ContentEvent` (Granite.Content), topic `granite.contentevent.avro.<env>`.
- **`server.agent`**: `KafkaAvroAgentEventSender` and `AgentEventOutboxEventReceiver` for `AgentEvent` (Granite.Agent), topic `granite.agentevent.avro.<env>`.
- **`server.client`**: `KafkaAvroClientEventSender` and `ClientEventOutboxEventReceiver` for `ClientEvent` (Granite.Client), topic `granite.clientevent.avro.<env>`.
- **`server.systemdescriptor`**: `KafkaAvroSystemDescriptorEventSender` and `SystemDescriptorEventOutboxEventReceiver` for `SystemDescriptorEvent` (Granite.SystemDescriptor), topic `granite.systemdescriptorevent.avro.<env>`.
- `server.notification`: `NotificationReceivers` adds Strata's `EmailMessageOutboxEventReceiver` (over `JavaMailMessageSender`, SMTP settings `mail.smtp.host`, `mail.smtp.port`, `mail.smtp.user`, `mail.smtp.password` and the optional `mail.smtp.ssl.trust` from `MAIL_SMTP_*`; `MailConfiguration` drops blank `mail.*` settings, because JavaMail treats a set but empty `mail.smtp.ssl.trust` as "trust no host". Set `MAIL_SMTP_SSL_TRUST=<smtp host>` only where TLS to the mail server is intercepted, for example by antivirus SSL scanning on a developer machine: it skips certificate validation for that host) for `IEmailMessage` when `granite.outbox.notifications.email.enabled=true` (`OUTBOX_EMAIL_ENABLED`, default `false`), and `TextMessageOutboxEventReceiver` (over `TeleSignMessageSender`, `telesign.customerId`, `telesign.apiKey` from `TELESIGN_*`) for `ITextMessage` when `granite.outbox.notifications.text.enabled=true` (`OUTBOX_TEXT_ENABLED`, default `false`). Session writes these rows for the two-factor login code; the row is deleted once sent. An enabled channel without its settings fails at startup. `NotificationReceiversTest` covers it.
- `HostConfiguration.receiverMapProvider` maps each event's simple name (`UserEvent`, `FeedbackEvent`, `SurveyEvent`, `ContentEvent`, `AgentEvent`, `ClientEvent`, `SessionEvent`, `SystemDescriptorEvent`) to its receiver; topics `granite.<entity>event.avro.<env>` (`<env>` is `local`, `dev`, `test` or `prod`), read from `granite.outbox.topics.userevent`, `.feedbackevent`, `.surveyevent`, `.contentevent`, `.agentevent`, `.clientevent`, `.sessionevent` and `.systemdescriptorevent` in `application-<profile>.properties`; a missing or blank one fails at startup (`missing property granite.outbox.topics.<name>`). Locally (`application-local.properties`) the broker is the cp-all-in-one Kafka at `host.docker.internal:9094` and the Schema Registry `http://host.docker.internal:8081`; port 9094 is a broker listener that advertises `host.docker.internal`, because the `localhost:9092` listener advertises `localhost`, which inside the pod is the pod itself. Because every service shares one database per environment, this single host relays all of their outbox rows. It adds the `NotificationReceivers` entries (`IEmailMessage`, `ITextMessage`) when enabled.

- Polling (Strata.Outbox 1.1.0-SNAPSHOT, `StrataPollingOutboxServerConfiguration`): two lanes, each with its own poller thread and routing pool, so Kafka-bound events can never delay notifications. Lane `notification` handles `IEmailMessage` and `ITextMessage` (defaults: 2 routing threads, batch 50, poll every 500 ms); lane `default` handles every other event type (4 threads, batch 100, 1000 ms). Within a lane, events of different `sourceId`s are routed in parallel and each `sourceId` keeps its order (a group stops at its first failure). Override with `strata.outbox.lanes.<notification|default>.threads`, `.batch-size` and `.poll-interval-ms`, or override the `outboxLanes(IConfiguration)` bean. A notification with an `expires` in the past (Session sets it to the code lifetime) is deleted without being sent. The schema needs the `outboxevent.expires` column and the `idx_outboxevent_status_eventtype_created` index (see the Strata.Outbox README; `ddl-auto=update` adds them in `local`/`development`).

#### Granite.Outbox.Server security (`server.configuration`)

- `GraniteOutboxSecurityConfiguration` — `@EnableWebSecurity`; declares exactly one `SecurityFilterChain`, built by the Granite.Foundation `GraniteJwtCheckSecurity.jwtCheckChain(...)` in `REQUIRED` mode: a request without a valid Session-issued bearer (signature against the Session JWKS, expiry, issuer, audience) gets 401, except on the tokenless paths. There are no role or authority rules (the Gateway authorizes `/outbox-service/**`; in `production` it requires `SCOPE_internal`). The `jwtDecoder` bean uses `GraniteJwtDecoderFactory` with `GraniteResourceServerSettings.from(environment)` (`granite.security.jwt.jwk-set-uri` direct to Session Command, `granite.security.jwt.ssl-bundle`). Protected seams: `getTokenlessPathPatterns(Environment)` (default `GraniteJwtCheckSecurity.defaultTokenlessPaths`: `OPTIONS`, `${strata.health.base-path}/**` (`/outbox-service/health/**`), `/error`, springdoc paths outside `production`) and `createJwkSetRestOperations(ObjectProvider<SslBundles>,Environment)`. `OutboxSecurityFilterChainTest` (ServerTest) covers no token, untrusted, expired and wrong-audience tokens (401), a valid token and the tokenless health path.

#### Granite.Outbox.ServiceHost

The Spring Boot application entry point. `HostConfiguration` extends Strata `StrataPollingOutboxServerConfiguration` and imports `HealthCheckConfiguration` and `GraniteOutboxSecurityConfiguration`; `OutboxServiceHost` keeps `SecurityAutoConfiguration` excluded because the imported configuration enables web security itself. Every profile sets `granite.security.jwt.jwk-set-uri=https://granite-session-commandhost:443/.well-known/jwks.json` and `granite.security.jwt.ssl-bundle=granite-services` (as the User hosts do); the Session Command JWKS network policy admits the Outbox pods. The request-logging filter logs the query string only (no headers or payload, so bearer tokens are never logged).

### Dependencies

The Server component depends on:

- `strata.outbox:strata-outbox-server` — Outbox polling and relay infrastructure
- `strata.foundation:strata-foundation-kafka` — Kafka producer abstractions and Avro serialization (`AbstractKafkaAvroEventSender`, `IKafkaConfigurationProvider`)
- `granite.user:granite-user-service` — User event interfaces (`IUserEventSender`, `UserEvent`)
- `granite.feedback:granite-feedback-service` — Feedback event interfaces (`IFeedbackEventSender`, `FeedbackEvent`)
- `granite.survey:granite-survey-service` — Survey event interfaces (`ISurveyEventSender`, `SurveyEvent`)
- `granite.content:granite-content-service` — Content event interfaces (`IContentEventSender`, `ContentEvent`)
- `granite.agent:granite-agent-service` — Agent event interfaces (`IAgentEventSender`, `AgentEvent`)
- `granite.foundation:granite-foundation-core` and `spring-boot-starter-security` — the shared JWT check chain

As additional Granite microservices are added, corresponding event sender implementations will be added to the Server component (e.g., `KafkaAvroFrontEndControllerEventSender`).

## Commonly Used Design Patterns

### Strategy (Event Sending)

Each entity type has its own `IUserEventSender` (or equivalent) implementation. The Outbox microservice provides the Kafka/Avro implementation (`KafkaAvroUserEventSender`), while the originating microservice may use alternative implementations (`MockUserEventSender`, `OnCommitUserEventSender`) depending on environment and configuration. This strategy pattern allows event delivery to be swapped without changing service code.

### Transactional Outbox (Consumer Side)

While the command-side microservices (User, FrontEndController) write events to their outbox tables, the Outbox microservice is the consumer side — it polls those outbox tables and relays events to Kafka. The `strata-outbox-server` library provides the polling and relay infrastructure.

### Abstract Event Sender

`KafkaAvroUserEventSender` extends `AbstractKafkaAvroEventSender<UserEvent>`, which handles Kafka producer setup, Avro serialization, and message sending. Subclasses provide:

- The Kafka configuration (via `IKafkaConfigurationProvider`)
- A partition key extractor function (`e -> e.getSourceId().toString()`)
- The event class type (`UserEvent.class`)
- The target Kafka topic name

## Preferred Coding Style and Idioms

### Interface Naming

All interfaces are prefixed with `I`. Examples: `IUserEventSender`, `IKafkaConfigurationProvider`.

### Class and Method Formatting

The `class` keyword and the `implements`/`extends` clause each start on their own line. Opening braces are on their own line (Allman style). Method return types are on a separate line from the method name. Example:

```java
//////////////////////////////////////////////////////////////////////////////
// KafkaAvroUserEventSender.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.user;

public
class KafkaAvroUserEventSender
    extends AbstractKafkaAvroEventSender<UserEvent>
    implements IUserEventSender
{
    public
    KafkaAvroUserEventSender(IKafkaConfigurationProvider provider,String topic)
    {
        super(
            provider.get(),
            e -> e.getSourceId().toString(),
            UserEvent.class,
            topic);
    }
}

//////////////////////////////////////////////////////////////////////////////
```

Key formatting rules:

- **File header/footer**: Every Java file begins and ends with a `//////////////////////////////////////////////////////////////////////////////` comment. The second line contains the filename as a comment.
- **`class` on its own line**: The access modifier (`public`) is on one line, and `class ClassName` is on the next line. `extends` and `implements` clauses are indented on subsequent lines.
- **Method return type on its own line**: The access modifier and return type are on one line, and the method name with parameters is on the next line.
- **Allman brace style**: Opening braces `{` are on their own line for classes, methods, constructors, and control structures.
- **Column alignment**: Related field declarations are column-aligned by type and name.
- **Minimal space after commas**: Method calls and declarations use `(param1,param2)` with no space after commas in most cases.