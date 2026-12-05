//////////////////////////////////////////////////////////////////////////////
// GraniteFeedbackCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.feedback.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualCommandHostConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({GraniteFeedbackCommandModule.class})
public
class GraniteFeedbackCommandHostConfiguration
    extends GraniteIndividualCommandHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
