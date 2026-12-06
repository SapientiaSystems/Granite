//////////////////////////////////////////////////////////////////////////////
// GraniteHelpQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.help.server.configuration;

import granite.agent.server.configuration.GraniteAgentQueryModule;
import granite.content.server.application.IContentSearchEngine;
import granite.content.server.application.KeywordContentSearchEngine;
import granite.content.server.configuration.GraniteContentQueryModule;
import granite.feedback.server.configuration.GraniteFeedbackQueryModule;
import granite.foundation.core.configuration.GraniteGroupedQueryHostConfiguration;
import granite.survey.server.configuration.GraniteSurveyQueryModule;
import granite.systemdescriptor.server.configuration.GraniteSystemDescriptorQueryModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.SingletonScoped;

@Configuration
@Import({
    GraniteContentQueryModule.class,
    GraniteAgentQueryModule.class,
    GraniteFeedbackQueryModule.class,
    GraniteSurveyQueryModule.class,
    GraniteSystemDescriptorQueryModule.class})
public
class GraniteHelpQueryHostConfiguration
    extends GraniteGroupedQueryHostConfiguration
{
    @Bean
    @SingletonScoped
    public IContentSearchEngine
    contentSearchEngine()
    {
        return new KeywordContentSearchEngine();
    }
}

//////////////////////////////////////////////////////////////////////////////
