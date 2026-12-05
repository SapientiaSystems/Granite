//////////////////////////////////////////////////////////////////////////////
// GraniteAgentCommandModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.agent.server.configuration;

import granite.agent.server.agent.AgentTurnRunner;
import granite.agent.server.agent.IDelegatedTokenSource;
import granite.agent.server.application.AgentCommandService;
import granite.agent.server.application.ApplicationConfiguration;
import granite.agent.server.application.ITransactionalAgentCommandService;
import granite.agent.server.application.MappingModule;
import granite.agent.server.domain.DomainConfiguration;
import granite.agent.server.domain.IConversationRepository;
import granite.agent.server.platform.AgentCommandServiceController;
import granite.agent.server.platform.OutboxEventAgentEventSender;
import granite.agent.service.event.IAgentEventSender;
import granite.agent.service.requestreply.IAgentCommandService;
import org.modelmapper.ModelMapper;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;

import java.time.Clock;

@Configuration
@Import({
    ApplicationConfiguration.class,
    DomainConfiguration.class})
public
class GraniteAgentCommandModule
{
    @Bean
    @RequestScoped
    public AgentCommandServiceController
    agentCommandServiceController(IAgentCommandService service)
    {
        return new AgentCommandServiceController(service);
    }

    @Bean
    @RequestScoped
    public IAgentEventSender
    agentEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventAgentEventSender(repository);
    }

    @Bean
    @RequestScoped
    public ITransactionalAgentCommandService
    agentCommandService(
        IConversationRepository repository,
        IAgentEventSender       sender,
        ModelMapper             mapper,
        Clock                   clock,
        AgentTurnRunner         agentTurnRunner,
        IDelegatedTokenSource   delegatedTokenSource)
    {
        return new AgentCommandService(repository,sender,mapper,clock,agentTurnRunner,delegatedTokenSource);
    }

    @Bean
    @SingletonScoped
    public Module
    agentMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    agentCommandOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Agent")
                .pathsToMatch(
                    "/agent-command-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.agent.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
