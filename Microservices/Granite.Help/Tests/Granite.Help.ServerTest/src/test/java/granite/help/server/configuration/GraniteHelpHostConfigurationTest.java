//////////////////////////////////////////////////////////////////////////////
// GraniteHelpHostConfigurationTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.help.server.configuration;

import granite.agent.server.agent.AgentTurnRunner;
import granite.agent.server.agent.IDelegatedTokenSource;
import granite.agent.server.platform.AgentCommandServiceController;
import granite.agent.server.platform.AgentQueryServiceController;
import granite.agent.service.event.IAgentEventSender;
import granite.agent.service.requestreply.IAgentCommandService;
import granite.agent.service.requestreply.IAgentQueryService;
import granite.content.server.application.IContentSearchEngine;
import granite.content.server.platform.ContentCommandServiceController;
import granite.content.server.platform.ContentQueryServiceController;
import granite.content.server.source.ContentSynchronizer;
import granite.content.service.event.IContentEventSender;
import granite.content.service.requestreply.IContentCommandService;
import granite.content.service.requestreply.IContentQueryService;
import granite.feedback.server.platform.FeedbackCommandServiceController;
import granite.feedback.server.platform.FeedbackQueryServiceController;
import granite.feedback.service.event.IFeedbackEventSender;
import granite.feedback.service.requestreply.IFeedbackCommandService;
import granite.feedback.service.requestreply.IFeedbackQueryService;
import granite.survey.server.platform.SurveyCommandServiceController;
import granite.survey.server.platform.SurveyQueryServiceController;
import granite.survey.service.event.ISurveyEventSender;
import granite.survey.service.requestreply.ISurveyCommandService;
import granite.survey.service.requestreply.ISurveyQueryService;
import granite.systemdescriptor.server.application.ISystemStatusChecker;
import granite.systemdescriptor.server.platform.SystemDescriptorCommandServiceController;
import granite.systemdescriptor.server.platform.SystemDescriptorQueryServiceController;
import granite.systemdescriptor.server.platform.SystemDescriptorSynchronizer;
import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorCommandService;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.RequestContextHolder;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.server.spring.inject.RequestAttributeMap;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("CommitStage")
public
class GraniteHelpHostConfigurationTest
{
    @BeforeEach
    public void
    setUp()
    {
        RequestContextHolder.setRequestAttributes(new RequestAttributeMap());
    }

    @AfterEach
    public void
    tearDown()
    {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void
    commandHostProvidesEveryBeanItsModulesNeed()
    {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(HelpCommandTestConfiguration.class))
        {
            assertBeans(
                context,
                List.of(
                    ContentCommandServiceController.class,
                    AgentCommandServiceController.class,
                    FeedbackCommandServiceController.class,
                    SurveyCommandServiceController.class,
                    SystemDescriptorCommandServiceController.class,
                    IContentCommandService.class,
                    IAgentCommandService.class,
                    IFeedbackCommandService.class,
                    ISurveyCommandService.class,
                    ISystemDescriptorCommandService.class,
                    IContentEventSender.class,
                    IAgentEventSender.class,
                    IFeedbackEventSender.class,
                    ISurveyEventSender.class,
                    ISystemDescriptorEventSender.class,
                    IOutboxEventRepository.class,
                    IContentSearchEngine.class,
                    ContentSynchronizer.class,
                    SystemDescriptorSynchronizer.class,
                    AgentTurnRunner.class,
                    IDelegatedTokenSource.class,
                    SecurityFilterChain.class));
            assertEquals(5,context.getBeansOfType(Module.class).size());
            assertEquals(Set.of("Content","Agent","Feedback","Survey","SystemDescriptor"),groups(context));
        }
    }

    @Test
    public void
    queryHostProvidesEveryBeanItsModulesNeed()
    {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(HelpQueryTestConfiguration.class))
        {
            assertBeans(
                context,
                List.of(
                    ContentQueryServiceController.class,
                    AgentQueryServiceController.class,
                    FeedbackQueryServiceController.class,
                    SurveyQueryServiceController.class,
                    SystemDescriptorQueryServiceController.class,
                    IContentQueryService.class,
                    IAgentQueryService.class,
                    IFeedbackQueryService.class,
                    ISurveyQueryService.class,
                    ISystemDescriptorQueryService.class,
                    ISystemStatusChecker.class,
                    IContentSearchEngine.class,
                    SecurityFilterChain.class));
            assertEquals(5,context.getBeansOfType(Module.class).size());
            assertEquals(Set.of("Content","Agent","Feedback","Survey","SystemDescriptor"),groups(context));
        }
    }

    private void
    assertBeans(AnnotationConfigApplicationContext context,List<Class<?>> types)
    {
        types.forEach(type -> assertNotNull(context.getBean(type),type.getName()));
    }

    private Set<String>
    groups(AnnotationConfigApplicationContext context)
    {
        return
            context
                .getBeansOfType(GroupedOpenApi.class)
                .values()
                .stream()
                .map(GroupedOpenApi::getGroup)
                .collect(Collectors.toSet());
    }
}

//////////////////////////////////////////////////////////////////////////////
