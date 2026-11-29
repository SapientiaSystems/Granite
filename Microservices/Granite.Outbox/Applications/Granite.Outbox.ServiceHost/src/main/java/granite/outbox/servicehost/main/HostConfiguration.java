//////////////////////////////////////////////////////////////////////////////
// HostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.servicehost.main;

import granite.feedback.service.event.FeedbackEvent;
import granite.outbox.server.feedback.FeedbackEventOutboxEventReceiver;
import granite.outbox.server.feedback.KafkaAvroFeedbackEventSender;
import granite.outbox.server.survey.KafkaAvroSurveyEventSender;
import granite.outbox.server.survey.SurveyEventOutboxEventReceiver;
import granite.survey.service.event.SurveyEvent;
import granite.outbox.server.agent.KafkaAvroAgentEventSender;
import granite.outbox.server.agent.AgentEventOutboxEventReceiver;
import granite.agent.service.event.AgentEvent;
import granite.outbox.server.content.KafkaAvroContentEventSender;
import granite.outbox.server.content.ContentEventOutboxEventReceiver;
import granite.content.service.event.ContentEvent;
import granite.outbox.server.client.ClientEventOutboxEventReceiver;
import granite.outbox.server.client.KafkaAvroClientEventSender;
import granite.client.service.event.ClientEvent;
import granite.user.service.event.UserEvent;
import granite.outbox.server.configuration.GraniteOutboxSecurityConfiguration;
import granite.outbox.server.notification.NotificationReceivers;
import granite.outbox.server.polling.GranitePollingConfiguration;
import granite.outbox.server.user.KafkaAvroUserEventSender;
import granite.outbox.server.user.UserEventOutboxEventReceiver;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.filter.CommonsRequestLoggingFilter;
import strata.foundation.core.configuration.IConfiguration;
import strata.foundation.core.inject.IInjector;
import strata.foundation.kafka.event.IKafkaConfigurationProvider;
import strata.foundation.kafka.event.KafkaConfigurationProvider;
import strata.foundation.spring.inject.SingletonScoped;
import strata.foundation.spring.inject.SpringConfigurationProvider;
import strata.foundation.spring.inject.ScopeConfiguration;
import strata.foundation.spring.inject.SpringInjector;
import strata.outbox.core.receiver.IOutboxEventReceiver;
import strata.outbox.core.receiver.IOutboxEventReceiverMapProvider;
import strata.outbox.server.configuration.StrataPollingOutboxServerConfiguration;
import strata.server.spring.health.HealthCheckConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
@EnableTransactionManagement
@EnableAsync
@Import({
    HealthCheckConfiguration.class,
    GraniteOutboxSecurityConfiguration.class,
    ScopeConfiguration.class,
    GranitePollingConfiguration.class})
public
class HostConfiguration
    extends StrataPollingOutboxServerConfiguration
{
    @Override
    @Bean
    public IOutboxEventReceiverMapProvider
    receiverMapProvider(IConfiguration configuration)
    {
        IKafkaConfigurationProvider provider =
            new KafkaConfigurationProvider(configuration);
        Map<String,IOutboxEventReceiver> receivers = new LinkedHashMap<>(
                Map.of(
                    UserEvent
                        .class
                        .getSimpleName(),
                    new UserEventOutboxEventReceiver(
                        new KafkaAvroUserEventSender(
                            provider,
                            "granite.userevent.avro")),
                    FeedbackEvent
                        .class
                        .getSimpleName(),
                    new FeedbackEventOutboxEventReceiver(
                        new KafkaAvroFeedbackEventSender(
                            provider,
                            "granite.feedbackevent.avro")),
                    SurveyEvent
                        .class
                        .getSimpleName(),
                    new SurveyEventOutboxEventReceiver(
                        new KafkaAvroSurveyEventSender(
                            provider,
                            "granite.surveyevent.avro")),
                    ContentEvent
                        .class
                        .getSimpleName(),
                    new ContentEventOutboxEventReceiver(
                        new KafkaAvroContentEventSender(
                            provider,
                            "granite.contentevent.avro")),
                    AgentEvent
                        .class
                        .getSimpleName(),
                    new AgentEventOutboxEventReceiver(
                        new KafkaAvroAgentEventSender(
                            provider,
                            "granite.agentevent.avro")),
                    ClientEvent
                        .class
                        .getSimpleName(),
                    new ClientEventOutboxEventReceiver(
                        new KafkaAvroClientEventSender(
                            provider,
                            "granite.clientevent.avro"))));

        receivers.putAll(new NotificationReceivers(configuration).get());
        return () -> receivers;
    }

    @Bean
    @SingletonScoped
    public IInjector
    injector(ApplicationContext context)
    {
        return new SpringInjector(context);
    }

    @Bean
    @SingletonScoped
    public IConfiguration
    configuration(Environment environment)
    {
        return
            new SpringConfigurationProvider(environment).get();
    }

    @Bean
    public CommonsRequestLoggingFilter
    requestLoggingFilter()
    {
        CommonsRequestLoggingFilter filter = new CommonsRequestLoggingFilter();

        filter.setIncludeQueryString(true);
        filter.setIncludePayload(false);
        filter.setIncludeHeaders(false);
        filter.setAfterMessagePrefix("REQUEST DATA: ");
        return filter;
    }
}

//////////////////////////////////////////////////////////////////////////////
