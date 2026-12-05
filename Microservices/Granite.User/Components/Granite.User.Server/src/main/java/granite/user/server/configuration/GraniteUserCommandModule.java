//////////////////////////////////////////////////////////////////////////////
// GraniteUserCommandModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.configuration;

import granite.user.server.application.ApplicationConfiguration;
import granite.user.server.application.ITransactionalUserCommandService;
import granite.user.server.application.MappingModule;
import granite.user.server.domain.DomainConfiguration;
import granite.user.server.platform.UserCommandServiceController;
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
class GraniteUserCommandModule
{
    @Bean
    @RequestScoped
    public UserCommandServiceController
    userCommandServiceController(ITransactionalUserCommandService service)
    {
        return new UserCommandServiceController(service);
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
    userCommandOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("User")
                .pathsToMatch(
                    "/user-command-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.user.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
