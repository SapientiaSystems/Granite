//////////////////////////////////////////////////////////////////////////////
// GraniteSystemDescriptorCommandModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.configuration;

import granite.systemdescriptor.server.application.ApplicationConfiguration;
import granite.systemdescriptor.server.application.ITransactionalSystemDescriptorCommandService;
import granite.systemdescriptor.server.application.MappingModule;
import granite.systemdescriptor.server.domain.DomainConfiguration;
import granite.systemdescriptor.server.platform.OutboxEventSystemDescriptorEventSender;
import granite.systemdescriptor.server.platform.PlatformConfiguration;
import granite.systemdescriptor.server.platform.SystemDescriptorCommandServiceController;
import granite.systemdescriptor.server.platform.SystemDescriptorSynchronizer;
import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorCommandService;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;

@Configuration
@Import({
    ApplicationConfiguration.class,
    DomainConfiguration.class,
    PlatformConfiguration.class})
public
class GraniteSystemDescriptorCommandModule
{
    @Bean
    @RequestScoped
    public SystemDescriptorCommandServiceController
    systemDescriptorCommandServiceController(ISystemDescriptorCommandService service)
    {
        return new SystemDescriptorCommandServiceController(service);
    }

    @Bean
    @RequestScoped
    public ISystemDescriptorEventSender
    systemDescriptorEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventSystemDescriptorEventSender(repository);
    }

    @Bean
    @SingletonScoped
    public SystemDescriptorSynchronizer
    systemDescriptorSynchronizer(ObjectProvider<ITransactionalSystemDescriptorCommandService> commandService)
    {
        return new SystemDescriptorSynchronizer(commandService);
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
    systemDescriptorCommandOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("SystemDescriptor")
                .pathsToMatch(
                    "/systemdescriptor-command-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.systemdescriptor.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
