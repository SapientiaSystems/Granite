//////////////////////////////////////////////////////////////////////////////
// GraniteFeedbackQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.feedback.server.configuration;

import granite.feedback.server.application.ApplicationConfiguration;
import granite.feedback.server.application.MappingModule;
import granite.feedback.server.domain.DomainConfiguration;
import granite.feedback.server.platform.FeedbackQueryServiceController;
import granite.feedback.service.requestreply.IFeedbackQueryService;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;

@Configuration
@Import({
    ApplicationConfiguration.class,
    DomainConfiguration.class})
public
class GraniteFeedbackQueryModule
{
    @Bean
    @RequestScoped
    public FeedbackQueryServiceController
    feedbackQueryServiceController(IFeedbackQueryService service)
    {
        return new FeedbackQueryServiceController(service);
    }

    @Bean
    @SingletonScoped
    public Module
    feedbackMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    feedbackQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Feedback")
                .pathsToMatch(
                    "/feedback-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.feedback.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
