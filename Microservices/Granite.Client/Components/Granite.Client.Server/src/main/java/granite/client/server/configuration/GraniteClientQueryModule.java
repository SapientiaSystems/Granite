//////////////////////////////////////////////////////////////////////////////
// GraniteClientQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.client.server.configuration;

import granite.client.server.application.ApplicationConfiguration;
import granite.client.server.application.ITransactionalClientQueryService;
import granite.client.server.application.MappingModule;
import granite.client.server.domain.DomainConfiguration;
import granite.client.server.platform.ClientQueryServiceController;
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
class GraniteClientQueryModule
{
    @Bean
    @RequestScoped
    public ClientQueryServiceController
    clientQueryServiceController(ITransactionalClientQueryService service)
    {
        return new ClientQueryServiceController(service);
    }

    @Bean
    @SingletonScoped
    public Module
    clientMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    clientQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Client")
                .pathsToMatch(
                    "/client-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.client.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
