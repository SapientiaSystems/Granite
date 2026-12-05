//////////////////////////////////////////////////////////////////////////////
// GraniteSurveyCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.survey.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualCommandHostConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({GraniteSurveyCommandModule.class})
public
class GraniteSurveyCommandHostConfiguration
    extends GraniteIndividualCommandHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
