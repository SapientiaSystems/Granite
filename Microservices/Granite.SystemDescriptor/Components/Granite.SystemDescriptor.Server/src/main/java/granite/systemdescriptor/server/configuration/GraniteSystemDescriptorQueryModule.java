//////////////////////////////////////////////////////////////////////////////
// GraniteSystemDescriptorQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.configuration;

import granite.systemdescriptor.server.application.ApplicationConfiguration;
import granite.systemdescriptor.server.application.MappingModule;
import granite.systemdescriptor.server.domain.DomainConfiguration;
import granite.systemdescriptor.server.platform.PlatformConfiguration;
import granite.systemdescriptor.server.platform.SystemDescriptorQueryServiceController;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorQueryService;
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
    DomainConfiguration.class,
    PlatformConfiguration.class})
public
class GraniteSystemDescriptorQueryModule
{
    @Bean
    @RequestScoped
    public SystemDescriptorQueryServiceController
    systemDescriptorQueryServiceController(ISystemDescriptorQueryService service)
    {
        return new SystemDescriptorQueryServiceController(service);
    }

    @Bean
    @SingletonScoped
    public Module
    systemDescriptorMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    systemDescriptorQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("SystemDescriptor")
                .pathsToMatch(
                    "/systemdescriptor-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.systemdescriptor.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
