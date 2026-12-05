//////////////////////////////////////////////////////////////////////////////
// GraniteAgentQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.agent.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualQueryHostConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({GraniteAgentQueryModule.class})
public
class GraniteAgentQueryHostConfiguration
    extends GraniteIndividualQueryHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
