//////////////////////////////////////////////////////////////////////////////
// GraniteHelpCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.help.server.configuration;

import granite.feedback.server.configuration.GraniteFeedbackCommandModule;
import granite.foundation.core.configuration.GraniteGroupedCommandHostConfiguration;
import granite.survey.server.configuration.GraniteSurveyCommandModule;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({
    GraniteFeedbackCommandModule.class,
    GraniteSurveyCommandModule.class})
public
class GraniteHelpCommandHostConfiguration
    extends GraniteGroupedCommandHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
