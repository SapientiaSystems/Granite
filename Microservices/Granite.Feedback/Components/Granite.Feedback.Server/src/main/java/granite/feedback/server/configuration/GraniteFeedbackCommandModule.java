//////////////////////////////////////////////////////////////////////////////
// GraniteFeedbackCommandModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.feedback.server.configuration;

import granite.feedback.server.application.ApplicationConfiguration;
import granite.feedback.server.application.MappingModule;
import granite.feedback.server.domain.DomainConfiguration;
import granite.feedback.server.platform.FeedbackCommandServiceController;
import granite.feedback.server.platform.OutboxEventFeedbackEventSender;
import granite.feedback.service.event.IFeedbackEventSender;
import granite.feedback.service.requestreply.IFeedbackCommandService;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;

@Configuration
@Import({
    ApplicationConfiguration.class,
    DomainConfiguration.class})
public
class GraniteFeedbackCommandModule
{
    @Bean
    @RequestScoped
    public FeedbackCommandServiceController
    feedbackCommandServiceController(IFeedbackCommandService service)
    {
        return new FeedbackCommandServiceController(service);
    }

    @Bean
    @RequestScoped
    public IFeedbackEventSender
    feedbackEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventFeedbackEventSender(repository);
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
    feedbackCommandOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Feedback")
                .pathsToMatch(
                    "/feedback-command-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.feedback.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
