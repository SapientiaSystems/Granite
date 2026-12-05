//////////////////////////////////////////////////////////////////////////////
// GraniteContentQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.content.server.configuration;

import granite.content.server.application.ApplicationConfiguration;
import granite.content.server.application.MappingModule;
import granite.content.server.domain.DomainConfiguration;
import granite.content.server.platform.ContentQueryServiceController;
import granite.content.service.requestreply.IContentQueryService;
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
class GraniteContentQueryModule
{
    @Bean
    @RequestScoped
    public ContentQueryServiceController
    contentQueryServiceController(IContentQueryService service)
    {
        return new ContentQueryServiceController(service);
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
    contentQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Content")
                .pathsToMatch(
                    "/content-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.content.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
