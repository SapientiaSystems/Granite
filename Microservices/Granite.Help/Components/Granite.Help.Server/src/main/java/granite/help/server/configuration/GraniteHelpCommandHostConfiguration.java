//////////////////////////////////////////////////////////////////////////////
// GraniteHelpCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.help.server.configuration;

import granite.agent.server.agent.AgentSystemPrompt;
import granite.agent.server.agent.AgentTurnRunner;
import granite.agent.server.agent.IAgentProvider;
import granite.agent.server.agent.IAgentTool;
import granite.agent.server.agent.IDelegatedTokenSource;
import granite.agent.server.configuration.GraniteAgentCommandModule;
import granite.agent.server.configuration.GraniteAgentDefaults;
import granite.content.server.application.IContentSearchEngine;
import granite.content.server.application.ITransactionalContentCommandService;
import granite.content.server.application.KeywordContentSearchEngine;
import granite.content.server.configuration.GraniteContentCommandModule;
import granite.content.server.platform.OutboxEventContentEventSender;
import granite.content.server.source.ClasspathContentSource;
import granite.content.server.source.ContentSynchronizer;
import granite.content.server.source.IContentSource;
import granite.content.service.event.IContentEventSender;
import granite.feedback.server.configuration.GraniteFeedbackCommandModule;
import granite.foundation.core.configuration.GraniteGroupedCommandHostConfiguration;
import granite.survey.server.configuration.GraniteSurveyCommandModule;
import granite.systemdescriptor.server.configuration.GraniteSystemDescriptorCommandModule;
import jakarta.ws.rs.client.ClientBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.env.Environment;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;

import java.time.Clock;
import java.util.List;
import java.util.function.Supplier;

@Configuration
@Import({
    GraniteContentCommandModule.class,
    GraniteAgentCommandModule.class,
    GraniteFeedbackCommandModule.class,
    GraniteSurveyCommandModule.class,
    GraniteSystemDescriptorCommandModule.class})
public
class GraniteHelpCommandHostConfiguration
    extends GraniteGroupedCommandHostConfiguration
{
    @Autowired
    private Environment                environment;

    @Autowired
    private ObjectProvider<SslBundles> sslBundles;

    @Bean
    @SingletonScoped
    public IContentSearchEngine
    contentSearchEngine()
    {
        return new KeywordContentSearchEngine();
    }

    @Bean
    @RequestScoped
    public IContentEventSender
    contentEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventContentEventSender(repository);
    }

    @Bean
    @SingletonScoped
    public ContentSynchronizer
    contentSynchronizer(ObjectProvider<ITransactionalContentCommandService> commandService)
    {
        return new ContentSynchronizer(contentSources(),commandService);
    }

    @Bean
    @SingletonScoped
    public IAgentProvider
    agentProvider(Environment environment)
    {
        return new GraniteAgentDefaults(environment,sslBundles).agentProvider();
    }

    @Bean
    @Lazy
    @SingletonScoped
    public Supplier<String>
    agentServiceTokenSource(Environment environment)
    {
        return new GraniteAgentDefaults(environment,sslBundles).agentServiceTokenSource(this::createClientBuilder);
    }

    @Bean
    @SingletonScoped
    public IDelegatedTokenSource
    delegatedTokenSource(Environment environment,@Lazy Supplier<String> agentServiceTokenSource)
    {
        return
            new GraniteAgentDefaults(environment,sslBundles)
                .delegatedTokenSource(() -> createServiceClientBuilder(agentServiceTokenSource));
    }

    @Bean
    @SingletonScoped
    public AgentTurnRunner
    agentTurnRunner(IAgentProvider agentProvider,Clock clock,Environment environment,@Lazy Supplier<String> agentServiceTokenSource)
    {
        return
            new GraniteAgentDefaults(environment,sslBundles)
                .agentTurnRunner(
                    agentProvider,
                    agentTools(environment,agentServiceTokenSource),
                    agentSystemPrompt(),
                    clock);
    }

    protected List<IContentSource>
    contentSources()
    {
        return List.of(new ClasspathContentSource());
    }

    protected List<IAgentTool>
    agentTools(Environment environment,Supplier<String> serviceToken)
    {
        return new GraniteAgentDefaults(environment,sslBundles).agentTools(() -> createServiceClientBuilder(serviceToken));
    }

    protected String
    agentSystemPrompt()
    {
        return AgentSystemPrompt.GRANITE;
    }

    protected ClientBuilder
    createServiceClientBuilder(Supplier<String> serviceToken)
    {
        return new GraniteAgentDefaults(environment,sslBundles).createServiceClientBuilder(createClientBuilder(),serviceToken);
    }

    protected ClientBuilder
    createClientBuilder()
    {
        return new GraniteAgentDefaults(environment,sslBundles).createClientBuilder();
    }
}

//////////////////////////////////////////////////////////////////////////////
