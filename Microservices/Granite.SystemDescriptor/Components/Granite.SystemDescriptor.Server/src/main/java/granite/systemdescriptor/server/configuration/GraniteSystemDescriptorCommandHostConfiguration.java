//////////////////////////////////////////////////////////////////////////////
// GraniteSystemDescriptorCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualCommandHostConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({GraniteSystemDescriptorCommandModule.class})
public
class GraniteSystemDescriptorCommandHostConfiguration
    extends GraniteIndividualCommandHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
