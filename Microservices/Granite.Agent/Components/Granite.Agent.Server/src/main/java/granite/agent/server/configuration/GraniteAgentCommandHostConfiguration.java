//////////////////////////////////////////////////////////////////////////////
// GraniteAgentCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.agent.server.configuration;

import granite.agent.server.agent.AgentSystemPrompt;
import granite.agent.server.agent.AgentTurnRunner;
import granite.agent.server.agent.IAgentProvider;
import granite.agent.server.agent.IAgentTool;
import granite.agent.server.agent.IDelegatedTokenSource;
import granite.foundation.core.configuration.GraniteIndividualCommandHostConfiguration;
import jakarta.ws.rs.client.ClientBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.env.Environment;
import strata.foundation.spring.inject.SingletonScoped;

import java.time.Clock;
import java.util.List;
import java.util.function.Supplier;

@Configuration
@Import({GraniteAgentCommandModule.class})
public
class GraniteAgentCommandHostConfiguration
    extends GraniteIndividualCommandHostConfiguration
{
    public static final String CLIENT_ID     = GraniteAgentDefaults.CLIENT_ID;
    public static final String CLIENT_SECRET = GraniteAgentDefaults.CLIENT_SECRET;
    public static final String SSL_BUNDLE    = GraniteAgentDefaults.SSL_BUNDLE;

    @Autowired
    private Environment                environment;

    @Autowired
    private ObjectProvider<SslBundles> sslBundles;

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
