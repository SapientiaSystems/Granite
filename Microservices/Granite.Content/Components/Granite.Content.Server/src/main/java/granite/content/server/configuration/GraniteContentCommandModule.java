//////////////////////////////////////////////////////////////////////////////
// GraniteContentCommandModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.content.server.configuration;

import granite.content.server.application.ApplicationConfiguration;
import granite.content.server.application.MappingModule;
import granite.content.server.domain.DomainConfiguration;
import granite.content.server.platform.ContentCommandServiceController;
import granite.content.service.requestreply.IContentCommandService;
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
class GraniteContentCommandModule
{
    @Bean
    @RequestScoped
    public ContentCommandServiceController
    contentCommandServiceController(IContentCommandService service)
    {
        return new ContentCommandServiceController(service);
    }

    @Bean
    @SingletonScoped
    public Module
    contentMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    contentCommandOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Content")
                .pathsToMatch(
                    "/content-command-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.content.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
