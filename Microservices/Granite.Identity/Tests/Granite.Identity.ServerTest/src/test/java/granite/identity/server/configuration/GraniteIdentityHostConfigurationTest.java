//////////////////////////////////////////////////////////////////////////////
// GraniteIdentityHostConfigurationTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.identity.server.configuration;

import granite.client.client.requestreply.IClientCommandServiceClient;
import granite.client.server.application.ClientIdGenerator;
import granite.client.server.application.ITransactionalClientCommandService;
import granite.client.server.application.ITransactionalClientQueryService;
import granite.client.server.platform.ClientCommandServiceController;
import granite.client.server.platform.ClientQueryServiceController;
import granite.client.service.event.IClientEventSender;
import granite.foundation.core.configuration.GraniteTokenlessPaths;
import granite.session.server.application.IApplicationLoginGate;
import granite.session.server.application.IJwkSetProvider;
import granite.session.server.application.IJwtTokenService;
import granite.session.server.application.IServiceTokenProvider;
import granite.session.server.application.ITransactionalSessionCommandService;
import granite.session.server.application.ITransactionalSessionQueryService;
import granite.session.server.platform.ClientTokenController;
import granite.session.server.platform.JwkSetController;
import granite.session.server.platform.SessionCommandServiceController;
import granite.session.server.platform.SessionPurgeJob;
import granite.session.server.platform.SessionQueryServiceController;
import granite.session.service.event.ISessionEventSender;
import granite.user.client.requestreply.IUserCommandServiceClient;
import granite.user.client.requestreply.IUserQueryServiceClient;
import granite.user.server.application.ITransactionalUserCommandService;
import granite.user.server.application.ITransactionalUserQueryService;
import granite.user.server.platform.AuthorityRenamer;
import granite.user.server.platform.UserBootstrapper;
import granite.user.server.platform.UserCommandServiceController;
import granite.user.server.platform.UserQueryServiceController;
import granite.user.service.event.IUserEventSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.RequestContextHolder;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.server.spring.inject.RequestAttributeMap;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class GraniteIdentityHostConfigurationTest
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
        try (AnnotationConfigApplicationContext context = createContext(IdentityCommandTestConfiguration.class,Map.of()))
        {
            assertBeans(
                context,
                List.of(
                    SessionCommandServiceController.class,
                    UserCommandServiceController.class,
                    ClientCommandServiceController.class,
                    JwkSetController.class,
                    ClientTokenController.class,
                    ITransactionalSessionCommandService.class,
                    ITransactionalUserCommandService.class,
                    ITransactionalClientCommandService.class,
                    IUserCommandServiceClient.class,
                    IUserQueryServiceClient.class,
                    IClientCommandServiceClient.class,
                    ISessionEventSender.class,
                    IUserEventSender.class,
                    IClientEventSender.class,
                    IOutboxEventRepository.class,
                    IJwtTokenService.class,
                    IJwkSetProvider.class,
                    IApplicationLoginGate.class,
                    SessionPurgeJob.class,
                    UserBootstrapper.class,
                    AuthorityRenamer.class,
                    ClientIdGenerator.class,
                    SecurityFilterChain.class));
            assertEquals(3,context.getBeansOfType(Module.class).size());
            assertEquals(Set.of("Session","User","Client"),groups(context));
            assertTrue(
                context
                    .getBean(GraniteTokenlessPaths.class)
                    .patterns()
                    .containsAll(List.of("/session-command-service/login","/.well-known/jwks.json")));
        }
    }

    @Test
    public void
    commandHostVerifiesSessionTokensWithItsOwnKeys()
    {
        try (AnnotationConfigApplicationContext context = createContext(IdentityCommandTestConfiguration.class,Map.of()))
        {
            String token = context.getBean(IServiceTokenProvider.class).getToken();
            Jwt    jwt   = context.getBean(JwtDecoder.class).decode(token);

            assertEquals("service:granite-session",jwt.getSubject());
        }
    }

    @Test
    public void
    queryHostProvidesEveryBeanItsModulesNeed()
    {
        try (AnnotationConfigApplicationContext context =
                 createContext(
                     IdentityQueryTestConfiguration.class,
                     Map.of("granite.security.jwt.jwk-set-uri","http://localhost:1/.well-known/jwks.json")))
        {
            assertBeans(
                context,
                List.of(
                    SessionQueryServiceController.class,
                    UserQueryServiceController.class,
                    ClientQueryServiceController.class,
                    ITransactionalSessionQueryService.class,
                    ITransactionalUserQueryService.class,
                    ITransactionalClientQueryService.class,
                    SecurityFilterChain.class,
                    JwtDecoder.class));
            assertEquals(3,context.getBeansOfType(Module.class).size());
            assertEquals(Set.of("Session","User","Client"),groups(context));
        }
    }

    private AnnotationConfigApplicationContext
    createContext(Class<?> configuration,Map<String,Object> properties)
    {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();

        context.getEnvironment().setActiveProfiles("local");
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test",properties));
        context.register(configuration);
        context.refresh();
        return context;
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
