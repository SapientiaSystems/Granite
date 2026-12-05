//////////////////////////////////////////////////////////////////////////////
// GraniteContentQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.content.server.configuration;

import granite.content.server.application.IContentSearchEngine;
import granite.content.server.application.KeywordContentSearchEngine;
import granite.foundation.core.configuration.GraniteIndividualQueryHostConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.SingletonScoped;

@Configuration
@Import({GraniteContentQueryModule.class})
public
class GraniteContentQueryHostConfiguration
    extends GraniteIndividualQueryHostConfiguration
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
