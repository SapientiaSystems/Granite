//////////////////////////////////////////////////////////////////////////////
// GraniteSystemDescriptorQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualQueryHostConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({GraniteSystemDescriptorQueryModule.class})
public
class GraniteSystemDescriptorQueryHostConfiguration
    extends GraniteIndividualQueryHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
