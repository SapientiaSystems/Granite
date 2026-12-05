//////////////////////////////////////////////////////////////////////////////
// GraniteSurveyQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.survey.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualQueryHostConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({GraniteSurveyQueryModule.class})
public
class GraniteSurveyQueryHostConfiguration
    extends GraniteIndividualQueryHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
