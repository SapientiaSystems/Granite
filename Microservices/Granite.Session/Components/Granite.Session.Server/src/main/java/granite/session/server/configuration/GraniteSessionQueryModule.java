//////////////////////////////////////////////////////////////////////////////
// GraniteSessionQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.configuration;

import granite.session.server.application.ApplicationConfiguration;
import granite.session.server.application.ITransactionalSessionQueryService;
import granite.session.server.application.MappingModule;
import granite.session.server.domain.DomainConfiguration;
import granite.session.server.platform.SessionQueryServiceController;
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
class GraniteSessionQueryModule
{
    @Bean
    @RequestScoped
    public SessionQueryServiceController
    sessionQueryServiceController(ITransactionalSessionQueryService service)
    {
        return new SessionQueryServiceController(service);
    }

    @Bean
    @SingletonScoped
    public Module
    sessionMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    sessionQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Session")
                .pathsToMatch(
                    "/session-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.session.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
