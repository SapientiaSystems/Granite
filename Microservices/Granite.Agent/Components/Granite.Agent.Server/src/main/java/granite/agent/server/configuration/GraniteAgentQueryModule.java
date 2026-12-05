//////////////////////////////////////////////////////////////////////////////
// GraniteAgentQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.agent.server.configuration;

import granite.agent.server.application.ApplicationConfiguration;
import granite.agent.server.application.MappingModule;
import granite.agent.server.domain.DomainConfiguration;
import granite.agent.server.platform.AgentQueryServiceController;
import granite.agent.service.requestreply.IAgentQueryService;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;

@Configuration
@Import({
    ApplicationConfiguration.class,
    DomainConfiguration.class})
public
class GraniteAgentQueryModule
{
    @Bean
    @RequestScoped
    public AgentQueryServiceController
    agentQueryServiceController(IAgentQueryService service)
    {
        return new AgentQueryServiceController(service);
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
    agentQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Agent")
                .pathsToMatch(
                    "/agent-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.agent.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
