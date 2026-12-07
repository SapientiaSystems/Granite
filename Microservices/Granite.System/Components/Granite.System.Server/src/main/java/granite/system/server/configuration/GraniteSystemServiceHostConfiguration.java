//////////////////////////////////////////////////////////////////////////////
// GraniteSystemServiceHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.system.server.configuration;

import granite.foundation.core.configuration.GraniteGroupedCommandHostConfiguration;
import granite.systemdescriptor.server.configuration.GraniteSystemDescriptorCommandModule;
import granite.systemdescriptor.server.configuration.GraniteSystemDescriptorQueryModule;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({
    GraniteSystemDescriptorCommandModule.class,
    GraniteSystemDescriptorQueryModule.class})
public
class GraniteSystemServiceHostConfiguration
    extends GraniteGroupedCommandHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
