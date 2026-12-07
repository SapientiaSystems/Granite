//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorMappingConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.configuration;

import granite.systemdescriptor.server.application.MappingModule;
import org.modelmapper.Module;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import strata.foundation.spring.inject.SingletonScoped;

@Configuration
public
class SystemDescriptorMappingConfiguration
{
    @Bean
    @SingletonScoped
    public Module
    systemDescriptorMappingModule()
    {
        return new MappingModule();
    }
}

//////////////////////////////////////////////////////////////////////////////
