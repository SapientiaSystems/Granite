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
import granite.outbox.server.systemdescriptor.KafkaAvroSystemDescriptorEventSender;
import granite.outbox.server.systemdescriptor.SystemDescriptorEventOutboxEventReceiver;
import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import granite.outbox.server.session.SessionEventOutboxEventReceiver;
import granite.outbox.server.session.KafkaAvroSessionEventSender;
import granite.session.service.event.SessionEvent;
import granite.user.service.event.UserEvent;
import granite.outbox.server.configuration.GraniteOutboxSecurityConfiguration;
import granite.outbox.server.notification.NotificationReceivers;
import granite.outbox.server.user.KafkaAvroUserEventSender;
import granite.outbox.server.user.UserEventOutboxEventReceiver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.filter.CommonsRequestLoggingFilter;
import strata.foundation.core.configuration.IConfiguration;
import strata.foundation.kafka.event.IKafkaConfigurationProvider;
import strata.foundation.kafka.event.KafkaConfigurationProvider;
import strata.foundation.spring.inject.SingletonScoped;
import strata.foundation.spring.inject.SpringConfigurationProvider;
import strata.outbox.core.receiver.IOutboxEventReceiver;
import strata.outbox.core.receiver.IOutboxEventReceiverMapProvider;
import strata.outbox.server.configuration.StrataPollingOutboxServerConfiguration;
import strata.server.spring.health.HealthCheckConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
@EnableTransactionManagement
@EnableAsync
@Import({HealthCheckConfiguration.class,GraniteOutboxSecurityConfiguration.class})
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
                            topic(configuration,"userevent"))),
                    FeedbackEvent
                        .class
                        .getSimpleName(),
                    new FeedbackEventOutboxEventReceiver(
                        new KafkaAvroFeedbackEventSender(
                            provider,
                            topic(configuration,"feedbackevent"))),
                    SurveyEvent
                        .class
                        .getSimpleName(),
                    new SurveyEventOutboxEventReceiver(
                        new KafkaAvroSurveyEventSender(
                            provider,
                            topic(configuration,"surveyevent"))),
                    ContentEvent
                        .class
                        .getSimpleName(),
                    new ContentEventOutboxEventReceiver(
                        new KafkaAvroContentEventSender(
                            provider,
                            topic(configuration,"contentevent"))),
                    AgentEvent
                        .class
                        .getSimpleName(),
                    new AgentEventOutboxEventReceiver(
                        new KafkaAvroAgentEventSender(
                            provider,
                            topic(configuration,"agentevent"))),
                    ClientEvent
                        .class
                        .getSimpleName(),
                    new ClientEventOutboxEventReceiver(
                        new KafkaAvroClientEventSender(
                            provider,
                            topic(configuration,"clientevent"))),
                    SessionEvent
                        .class
                        .getSimpleName(),
                    new SessionEventOutboxEventReceiver(
                        new KafkaAvroSessionEventSender(
                            provider,
                            topic(configuration,"sessionevent"))),
                    SystemDescriptorEvent
                        .class
                        .getSimpleName(),
                    new SystemDescriptorEventOutboxEventReceiver(
                        new KafkaAvroSystemDescriptorEventSender(
                            provider,
                            topic(configuration,"systemdescriptorevent")))));

        receivers.putAll(new NotificationReceivers(configuration).get());
        return () -> receivers;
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

    private String
    topic(IConfiguration configuration,String name)
    {
        String key = "granite.outbox.topics." + name;
        String topic = configuration.getProperty(key);

        if (topic == null || topic.isBlank())
            throw new IllegalStateException("missing property " + key);

        return topic;
    }
}

//////////////////////////////////////////////////////////////////////////////
