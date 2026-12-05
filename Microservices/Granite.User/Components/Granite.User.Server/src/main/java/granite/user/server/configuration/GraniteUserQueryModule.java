//////////////////////////////////////////////////////////////////////////////
// GraniteUserQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.configuration;

import granite.user.server.application.ApplicationConfiguration;
import granite.user.server.application.ITransactionalUserQueryService;
import granite.user.server.application.MappingModule;
import granite.user.server.domain.DomainConfiguration;
import granite.user.server.platform.UserQueryServiceController;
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
class GraniteUserQueryModule
{
    @Bean
    @RequestScoped
    public UserQueryServiceController
    userQueryServiceController(ITransactionalUserQueryService service)
    {
        return new UserQueryServiceController(service);
    }

    @Bean
    @SingletonScoped
    public Module
    userMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    userQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("User")
                .pathsToMatch(
                    "/user-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.user.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
