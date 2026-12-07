//////////////////////////////////////////////////////////////////////////////
// ApplicationConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.server.domain.ISystemDescriptorRepository;
import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import strata.foundation.spring.inject.RequestScoped;

@Configuration
@EnableTransactionManagement
public
class ApplicationConfiguration
{
    @Bean
    @RequestScoped
    public ITransactionalSystemDescriptorCommandService
    systemDescriptorCommandService(
        ISystemDescriptorRepository  repository,
        ISystemDiscoverer            discoverer,
        ISystemDescriptorEventSender sender,
        ModelMapper                  mapper)
    {
        return new SystemDescriptorCommandService(repository,discoverer,sender,mapper);
    }

    @Bean
    @RequestScoped
    public ITransactionalSystemDescriptorQueryService
    systemDescriptorQueryService(
        ISystemDescriptorRepository repository,
        ISystemDiscoverer           discoverer,
        ISystemStatusChecker        checker,
        IPodLogReader               podLogReader,
        ModelMapper                 mapper)
    {
        return new SystemDescriptorQueryService(repository,discoverer,checker,podLogReader,mapper);
    }
}

//////////////////////////////////////////////////////////////////////////////
