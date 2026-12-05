//////////////////////////////////////////////////////////////////////////////
// GraniteSurveyQueryModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.survey.server.configuration;

import granite.survey.server.application.ApplicationConfiguration;
import granite.survey.server.application.MappingModule;
import granite.survey.server.domain.DomainConfiguration;
import granite.survey.server.platform.SurveyQueryServiceController;
import granite.survey.service.requestreply.ISurveyQueryService;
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
class GraniteSurveyQueryModule
{
    @Bean
    @RequestScoped
    public SurveyQueryServiceController
    surveyQueryServiceController(ISurveyQueryService service)
    {
        return new SurveyQueryServiceController(service);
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
    surveyQueryOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Survey")
                .pathsToMatch(
                    "/survey-query-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.survey.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
