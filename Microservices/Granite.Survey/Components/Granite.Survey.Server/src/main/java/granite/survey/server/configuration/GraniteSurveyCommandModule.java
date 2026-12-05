//////////////////////////////////////////////////////////////////////////////
// GraniteSurveyCommandModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.survey.server.configuration;

import granite.survey.server.application.ApplicationConfiguration;
import granite.survey.server.application.MappingModule;
import granite.survey.server.domain.DomainConfiguration;
import granite.survey.server.platform.OutboxEventSurveyEventSender;
import granite.survey.server.platform.SurveyCommandServiceController;
import granite.survey.service.event.ISurveyEventSender;
import granite.survey.service.requestreply.ISurveyCommandService;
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
class GraniteSurveyCommandModule
{
    @Bean
    @RequestScoped
    public SurveyCommandServiceController
    surveyCommandServiceController(ISurveyCommandService service)
    {
        return new SurveyCommandServiceController(service);
    }

    @Bean
    @RequestScoped
    public ISurveyEventSender
    surveyEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventSurveyEventSender(repository);
    }

    @Bean
    @SingletonScoped
    public Module
    surveyMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    surveyCommandOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Survey")
                .pathsToMatch(
                    "/survey-command-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.survey.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
