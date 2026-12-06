# Granite.Help (grouped hosts)

## Overview

Granite.Help hosts **Content**, **Agent**, **Feedback**, **Survey** and **SystemDescriptor** in one Command pod and one Query pod. It has no domain of its own: each host is a single flattened Spring context that imports the services' modules (`GraniteContentCommandModule`, `GraniteAgentCommandModule`, `GraniteFeedbackCommandModule`, `GraniteSurveyCommandModule`, `GraniteSystemDescriptorCommandModule`, and the Query modules) and declares their seams once. Service paths, contracts, events and tables are those of the five services (`Microservices/Granite.<Svc>/Claude.md`). These are the hosts Granite's Kubernetes overlays deploy; the individual hosts remain available for applications that host the services separately (root `CLAUDE.md`, "Hosts: grouped or individual").

## Project Structure

```
Granite.Help/
├── Applications/
│   ├── Granite.Help.CommandHost/   # port 8101, image granite-help-commandhost
│   └── Granite.Help.QueryHost/     # port 8102, image granite-help-queryhost
├── Components/
│   └── Granite.Help.Server/        # GraniteHelpCommandHostConfiguration, GraniteHelpQueryHostConfiguration
└── Tests/
    └── Granite.Help.ServerTest/    # contract test: both contexts start with every bean their modules need
```

## Configuration

- `GraniteHelpCommandHostConfiguration extends GraniteGroupedCommandHostConfiguration` imports the Content, Agent, Feedback, Survey and SystemDescriptor command modules. Seams:
  - Content: `contentSearchEngine()`, `contentEventSender(IOutboxEventRepository)`, `contentSynchronizer(ObjectProvider<ITransactionalContentCommandService>)`, protected `contentSources()` (default: the classpath `content/` documents)
  - Agent: `agentProvider(Environment)`, `agentServiceTokenSource(Environment)`, `delegatedTokenSource(...)`, `agentTurnRunner(...)`, protected `agentTools(Environment,Supplier<String>)`, `agentSystemPrompt()`, `createServiceClientBuilder(Supplier<String>)`, `createClientBuilder()`. Default bodies come from `GraniteAgentDefaults`, the same code `GraniteAgentCommandHostConfiguration` uses.
  - Feedback, Survey and SystemDescriptor have no seams beyond the base ones; their event senders (and SystemDescriptor's startup discovery and Kubernetes reader) live in their modules.
- `GraniteHelpQueryHostConfiguration extends GraniteGroupedQueryHostConfiguration` imports the five Query modules; seam `contentSearchEngine()`.
- Base seams (`configureMapper`, `getTokenlessPathPatterns`, `securityFilterChain`, `jwtDecoder`, ...) come from `GraniteHostConfiguration`.

Example: Poplar's own assistant tools, prompt and help content on the grouped host:

```java
@Configuration
public
class HostConfiguration
    extends GraniteHelpCommandHostConfiguration
{
    @Override
    protected List<IAgentTool>
    agentTools(Environment environment,Supplier<String> serviceToken)
    {
        List<IAgentTool> tools = new ArrayList<>(super.agentTools(environment,serviceToken));

        tools.add(new PoplarOrdersTool(createServiceClientBuilder(serviceToken)));
        return tools;
    }

    @Override
    protected String
    agentSystemPrompt()
    {
        return super.agentSystemPrompt() + "\n\n" + PoplarPrompt.TEXT;
    }
}
```

Poplar's Markdown under `content/poplar/` on the Help CommandHost classpath is synchronized at start, as on the Content CommandHost.

## Security

- One `SecurityFilterChain` (`REQUIRED` mode, default tokenless paths only). Both hosts verify tokens against `https://granite-session-commandhost:443/.well-known/jwks.json` (`granite.security.jwt.ssl-bundle=granite-services`), which the Kubernetes Service routes to the Identity Command pod.

## Properties

- `application.properties`: `server.port` 8101 / 8102, `spring.application.name=granite-help-{commandhost,queryhost}`, `jakarta.persistence.persistence-unit=help-server-domain`, `spring.jpa.mapping-resources=Feedback.orm.xml,SurveyResponse.orm.xml,ContentDocument.orm.xml,Conversation.orm.xml,SystemDescriptor.orm.xml,OutboxEvent.orm.xml`, `strata.health.base-path=/health`, `springdoc.api-docs.path=/v3/api-docs`, `springdoc.swagger-ui.path=/swagger-ui` (groups Content, Agent, Feedback, Survey, SystemDescriptor). `test` and `production` also set `granite.systemdescriptor.databases.writer`/`.reader` from `DB_HOST`/`DB_READER_HOST`.
- `application-<profile>.properties` (Command): the Agent's properties (`granite.agent.claude.*`, `granite.agent.max-steps`, `granite.agent.service-client.*`, the Session host for `issue-delegated-token`) next to the shared JWT and datasource settings.

## Kubernetes

- Deployments `granite-help-commandhost` and `granite-help-queryhost` (requests 500m / 768Mi, limits 2 / 1536Mi, JVM `-XX:MaxRAMPercentage=75.0`, HPA 1..2, probes on `/health/...`).
- The Command pod gets `AGENT_SERVICE_CLIENT_SECRET` (Secret `granite-agent-service-client`) and the optional `ANTHROPIC_API_KEY` (Secret `granite-agent-claude-api`).
- Services `granite-content-*`, `granite-agent-*`, `granite-feedback-*`, `granite-survey-*` and `granite-systemdescriptor-*` select these pods (targetPort 8101 / 8102).
- Both pods run as ServiceAccount `granite-systemdescriptor` (read-only Role on the namespace's pods, services, deployments, HPAs, ingresses and CloudNativePG clusters and poolers), which SystemDescriptor needs for discovery and status.

## Testing

- `Granite.Help.ServerTest` (`GraniteHelpHostConfigurationTest`, H2): both contexts start and provide every bean their modules need (a missing or ambiguous bean fails the start).
- The services' own ServerTests cover behavior; they run against the individual leaves, which share the modules.
