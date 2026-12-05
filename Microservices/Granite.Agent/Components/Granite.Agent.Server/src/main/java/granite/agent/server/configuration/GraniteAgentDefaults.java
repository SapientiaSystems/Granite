//////////////////////////////////////////////////////////////////////////////
// GraniteAgentDefaults.java
//////////////////////////////////////////////////////////////////////////////

package granite.agent.server.configuration;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import granite.agent.server.agent.AgentServiceTokenSource;
import granite.agent.server.agent.AgentTurnRunner;
import granite.agent.server.agent.ClaudeAgentProvider;
import granite.agent.server.agent.GetHelpArticleTool;
import granite.agent.server.agent.IAgentProvider;
import granite.agent.server.agent.IAgentTool;
import granite.agent.server.agent.IDelegatedTokenSource;
import granite.agent.server.agent.SearchHelpContentTool;
import granite.agent.server.agent.SessionDelegatedTokenSource;
import granite.agent.server.agent.UnavailableAgentProvider;
import granite.content.client.requestreply.ContentQueryServiceClient;
import granite.content.client.requestreply.IContentQueryServiceClient;
import granite.session.client.requestreply.SessionCommandServiceClient;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.ClientRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.core.env.Environment;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

public
class GraniteAgentDefaults
{
    public static final String CLIENT_ID     = "granite.agent.service-client.id";
    public static final String CLIENT_SECRET = "granite.agent.service-client.secret";
    public static final String SSL_BUNDLE    = "granite.agent.ssl-bundle";

    private final Environment                environment;
    private final ObjectProvider<SslBundles> sslBundles;

    public
    GraniteAgentDefaults(Environment environment,ObjectProvider<SslBundles> sslBundles)
    {
        this.environment = environment;
        this.sslBundles  = sslBundles;
    }

    public IAgentProvider
    agentProvider()
    {
        String key = environment.getProperty("granite.agent.claude.api-key","");

        if (key.isBlank())
        {
            LogManager.getLogger(getClass()).warn("granite.agent.claude.api-key is not set; the virtual assistant is unavailable");
            return new UnavailableAgentProvider();
        }

        return
            new ClaudeAgentProvider(
                AnthropicOkHttpClient
                    .builder()
                    .apiKey(key)
                    .timeout(Duration.parse(environment.getProperty("granite.agent.claude.timeout","PT2M")))
                    .maxRetries(environment.getProperty("granite.agent.claude.max-retries",Integer.class,2))
                    .build(),
                environment.getProperty("granite.agent.claude.model",ClaudeAgentProvider.DEFAULT_MODEL),
                environment.getProperty("granite.agent.claude.max-tokens",Long.class,ClaudeAgentProvider.DEFAULT_MAX_TOKENS),
                environment.getProperty("granite.agent.claude.effort","medium"));
    }

    public Supplier<String>
    agentServiceTokenSource(Supplier<ClientBuilder> clientBuilder)
    {
        return
            new AgentServiceTokenSource(
                () -> new SessionCommandServiceClient(clientBuilder.get(),environment.getProperty("session-command-service.base-url")),
                Clock.systemUTC(),
                environment.getProperty(CLIENT_ID,"granite-agent"),
                environment.getProperty(CLIENT_SECRET,""));
    }

    public IDelegatedTokenSource
    delegatedTokenSource(Supplier<ClientBuilder> serviceClientBuilder)
    {
        return
            new SessionDelegatedTokenSource(
                () -> new SessionCommandServiceClient(serviceClientBuilder.get(),environment.getProperty("session-command-service.base-url")),
                environment.getProperty(CLIENT_ID,"granite-agent"),
                environment.getProperty(CLIENT_SECRET,""));
    }

    public AgentTurnRunner
    agentTurnRunner(IAgentProvider agentProvider,List<IAgentTool> tools,String systemPrompt,Clock clock)
    {
        return
            new AgentTurnRunner(
                agentProvider,
                tools,
                systemPrompt,
                clock,
                environment.getProperty("granite.agent.max-steps",Integer.class,AgentTurnRunner.DEFAULT_MAX_STEPS));
    }

    public List<IAgentTool>
    agentTools(Supplier<ClientBuilder> serviceClientBuilder)
    {
        Supplier<IContentQueryServiceClient> content =
            () -> new ContentQueryServiceClient(serviceClientBuilder.get(),environment.getProperty("content-query-service.base-url"));

        return List.of(new SearchHelpContentTool(content),new GetHelpArticleTool(content));
    }

    public ClientBuilder
    createServiceClientBuilder(ClientBuilder clientBuilder,Supplier<String> serviceToken)
    {
        ClientRequestFilter bearer = context -> context.getHeaders().putSingle(HttpHeaders.AUTHORIZATION,"Bearer " + serviceToken.get());

        return clientBuilder.register(bearer);
    }

    public ClientBuilder
    createClientBuilder()
    {
        SslBundles bundles = sslBundles == null ? null : sslBundles.getIfAvailable();

        if (bundles == null)
            return ClientBuilder.newBuilder();

        return
            ClientBuilder
                .newBuilder()
                .sslContext(bundles.getBundle(environment.getProperty(SSL_BUNDLE,"granite-services")).createSslContext());
    }
}

//////////////////////////////////////////////////////////////////////////////
