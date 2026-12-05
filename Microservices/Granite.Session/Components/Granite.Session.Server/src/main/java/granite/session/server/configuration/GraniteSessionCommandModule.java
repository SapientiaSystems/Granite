//////////////////////////////////////////////////////////////////////////////
// GraniteSessionCommandModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.configuration;

import granite.foundation.core.configuration.GraniteTokenlessPaths;
import granite.session.server.application.ApplicationConfiguration;
import granite.session.server.application.ConcurrencyRetryingSessionCommandService;
import granite.session.server.application.IClientTokenIssuer;
import granite.session.server.application.IJwkSetProvider;
import granite.session.server.application.ITransactionalSessionCommandService;
import granite.session.server.application.MappingModule;
import granite.session.server.domain.DomainConfiguration;
import granite.session.server.platform.ClientTokenController;
import granite.session.server.platform.JwkSetController;
import granite.session.server.platform.SessionCommandServiceController;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;

import java.util.List;

@Configuration
@Import({
    ApplicationConfiguration.class,
    DomainConfiguration.class})
public
class GraniteSessionCommandModule
{
    public static final List<String> TOKENLESS_PATHS =
        List.of(
            "/session-command-service/login",
            "/session-command-service/refresh",
            "/session-command-service/resolve-session",
            "/session-command-service/issue-service-token",
            "/session-command-service/oauth2/token",
            "/.well-known/jwks.json");

    @Bean
    @RequestScoped
    public SessionCommandServiceController
    sessionCommandServiceController(ITransactionalSessionCommandService service)
    {
        return new SessionCommandServiceController(new ConcurrencyRetryingSessionCommandService(service));
    }

    @Bean
    public JwkSetController
    jwkSetController(IJwkSetProvider provider)
    {
        return new JwkSetController(provider);
    }

    @Bean
    public ClientTokenController
    clientTokenController(IClientTokenIssuer issuer)
    {
        return new ClientTokenController(issuer);
    }

    @Bean
    @SingletonScoped
    public GraniteTokenlessPaths
    sessionCommandTokenlessPaths()
    {
        return new GraniteTokenlessPaths(TOKENLESS_PATHS);
    }

    @Bean
    @SingletonScoped
    public Module
    sessionMappingModule()
    {
        return new MappingModule();
    }

    @Bean
    @SingletonScoped
    public GroupedOpenApi
    sessionCommandOpenApi()
    {
        return
            GroupedOpenApi
                .builder()
                .group("Session")
                .pathsToMatch(
                    "/session-command-service/**",
                    "/health/**")
                .packagesToScan(
                    "granite.session.server.platform",
                    "strata.server.spring.health")
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
