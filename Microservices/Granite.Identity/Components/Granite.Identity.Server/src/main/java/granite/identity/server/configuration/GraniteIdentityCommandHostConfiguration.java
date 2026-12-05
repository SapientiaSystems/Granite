//////////////////////////////////////////////////////////////////////////////
// GraniteIdentityCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.identity.server.configuration;

import granite.client.client.requestreply.ClientCommandServiceClient;
import granite.client.client.requestreply.IClientCommandServiceClient;
import granite.client.server.application.ClientIdGenerator;
import granite.client.server.configuration.GraniteClientCommandModule;
import granite.client.server.platform.JwtCallerSubject;
import granite.client.server.platform.OutboxEventClientEventSender;
import granite.client.service.event.IClientEventSender;
import granite.foundation.core.configuration.GraniteGroupedCommandHostConfiguration;
import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import granite.foundation.core.security.TwoFactorSettings;
import granite.session.server.application.ApplicationLoginGate;
import granite.session.server.application.IApplicationLoginGate;
import granite.session.server.application.IClientTokenIssuer;
import granite.session.server.application.IJwkSetProvider;
import granite.session.server.application.IJwtTokenService;
import granite.session.server.application.ILoginGate;
import granite.session.server.application.IOktaClient;
import granite.session.server.application.IRefreshTokenService;
import granite.session.server.application.IServiceTokenIssuer;
import granite.session.server.application.IServiceTokenProvider;
import granite.session.server.application.LoginMethods;
import granite.session.server.application.OktaGroupMappingCheck;
import granite.session.server.application.OktaSettings;
import granite.session.server.application.PasswordLoginSettings;
import granite.session.server.application.RefreshTokenService;
import granite.session.server.application.RequiredAuthoritiesCheck;
import granite.session.server.application.TwoFactorLoginSettings;
import granite.session.server.configuration.GraniteSessionCommandModule;
import granite.session.server.configuration.GraniteSessionDefaults;
import granite.session.server.configuration.TokenPathRedactingRequestLoggingFilter;
import granite.session.server.domain.IOktaLoginTransactionRepository;
import granite.session.server.domain.IPendingLoginRepository;
import granite.session.server.domain.ISessionRepository;
import granite.session.server.platform.OutboxEventSessionEventSender;
import granite.session.server.platform.SessionPurgeJob;
import granite.session.service.event.ISessionEventSender;
import granite.user.client.requestreply.IUserCommandServiceClient;
import granite.user.client.requestreply.IUserQueryServiceClient;
import granite.user.client.requestreply.UserCommandServiceClient;
import granite.user.client.requestreply.UserQueryServiceClient;
import granite.user.server.application.LoginLockoutPolicy;
import granite.user.server.application.PasswordPolicy;
import granite.user.server.configuration.GraniteUserCommandModule;
import granite.user.server.configuration.GraniteUserDefaults;
import granite.user.server.domain.IUserRepository;
import granite.user.server.platform.AuthorityRenamer;
import granite.user.server.platform.OutboxEventUserEventSender;
import granite.user.server.platform.UserBootstrapper;
import granite.user.service.event.IUserEventSender;
import jakarta.persistence.EntityManagerFactory;
import jakarta.ws.rs.client.ClientBuilder;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.filter.CommonsRequestLoggingFilter;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.outbox.core.sender.OutboxEventEmailMessageSender;
import strata.outbox.core.sender.OutboxEventTextMessageSender;
import strata.server.core.notification.IEmailMessageSender;
import strata.server.core.notification.ITextMessageSender;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@Configuration
@Import({
    GraniteSessionCommandModule.class,
    GraniteUserCommandModule.class,
    GraniteClientCommandModule.class})
public
class GraniteIdentityCommandHostConfiguration
    extends GraniteGroupedCommandHostConfiguration
{
    @Bean
    @SingletonScoped
    public ApplicationRolesManager
    applicationRoles()
    {
        return new GraniteApplicationRolesManagerSupplier().get();
    }

    @Bean
    @SingletonScoped
    public InitializingBean
    applicationRolesStartupLog(ApplicationRolesManager roles)
    {
        return
            () ->
                LogManager
                    .getLogger(getClass())
                    .info(
                        "application role catalog: {} (default {})",
                        roles.getRoleNames(),
                        roles.getDefaultRole());
    }

    @Bean
    @SingletonScoped
    public TwoFactorSettings
    twoFactorSettings(Environment environment)
    {
        return TwoFactorSettings.from(environment);
    }

    @Bean
    @SingletonScoped
    public PasswordEncoder
    passwordEncoder()
    {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    @SingletonScoped
    public LoginLockoutPolicy
    loginLockoutPolicy(Environment environment)
    {
        return new GraniteUserDefaults().loginLockoutPolicy(environment);
    }

    @Bean
    @SingletonScoped
    public PasswordPolicy
    passwordPolicy(Environment environment)
    {
        return new GraniteUserDefaults().passwordPolicy(environment);
    }

    @Bean
    @RequestScoped
    public IUserEventSender
    userEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventUserEventSender(repository);
    }

    @Bean
    @SingletonScoped
    public UserBootstrapper
    userBootstrapper(
        ObjectProvider<IUserRepository>          repositories,
        ObjectProvider<ISpringUnitOfWorkManager> unitOfWorkManagers,
        PasswordEncoder                          encoder,
        Environment                              environment,
        ApplicationRolesManager                  roles)
    {
        return
            new GraniteUserDefaults()
                .userBootstrapper(
                    repositories,
                    unitOfWorkManagers,
                    encoder,
                    environment,
                    roles,
                    bootstrapValues(environment));
    }

    @Bean
    @SingletonScoped
    public AuthorityRenamer
    authorityRenamer(
        ObjectProvider<IUserRepository>          repositories,
        ObjectProvider<ISpringUnitOfWorkManager> unitOfWorkManagers,
        ApplicationRolesManager                  roles)
    {
        return new AuthorityRenamer(repositories,unitOfWorkManagers,legacyAuthorityRenames(),roles);
    }

    protected Map<String,Object>
    bootstrapValues(Environment environment)
    {
        return new GraniteUserDefaults().bootstrapValues(environment);
    }

    protected Map<String,String>
    legacyAuthorityRenames()
    {
        return new GraniteUserDefaults().legacyAuthorityRenames();
    }

    @Bean
    @SingletonScoped
    public ClientIdGenerator
    clientIdGenerator(Environment environment)
    {
        return
            new ClientIdGenerator(
                environment.getProperty(ClientIdGenerator.PREFIX_PROPERTY,ClientIdGenerator.DEFAULT_PREFIX));
    }

    @Bean
    @SingletonScoped
    public Supplier<Optional<String>>
    clientCallerSubject()
    {
        return new JwtCallerSubject();
    }

    @Bean
    @RequestScoped
    public IClientEventSender
    clientEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventClientEventSender(repository);
    }

    @Bean
    @SingletonScoped
    public InitializingBean
    schemaInitializer(EntityManagerFactory factory)
    {
        return new GraniteSessionDefaults().schemaInitializer(factory);
    }

    @Override
    protected CommonsRequestLoggingFilter
    createRequestLoggingFilter()
    {
        return new TokenPathRedactingRequestLoggingFilter();
    }

    @Bean
    @RequestScoped
    public ISessionEventSender
    sessionEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventSessionEventSender(repository);
    }

    @Bean
    @RequestScoped
    public IEmailMessageSender
    loginCodeEmailSender(IOutboxEventRepository repository,TwoFactorLoginSettings settings)
    {
        return new OutboxEventEmailMessageSender(repository,settings.getCodeLifetime());
    }

    @Bean
    @RequestScoped
    public ITextMessageSender
    loginCodeTextSender(IOutboxEventRepository repository,TwoFactorLoginSettings settings)
    {
        return new OutboxEventTextMessageSender(repository,settings.getCodeLifetime());
    }

    @Bean
    @SingletonScoped
    public TwoFactorLoginSettings
    twoFactorLoginSettings(Environment environment)
    {
        return TwoFactorLoginSettings.from(environment);
    }

    @Bean
    @SingletonScoped
    public InitializingBean
    twoFactorStartupLog(TwoFactorSettings settings)
    {
        return new GraniteSessionDefaults().twoFactorStartupLog(settings);
    }

    @Bean
    @SingletonScoped
    public IJwtTokenService
    jwtTokenService(Environment environment,ResourceLoader loader)
    {
        return new GraniteSessionDefaults().jwtTokenService(environment,loader);
    }

    @Bean
    @SingletonScoped
    public IJwkSetProvider
    jwkSetProvider(Environment environment,ResourceLoader loader)
    {
        return new GraniteSessionDefaults().jwkSetProvider(environment,loader);
    }

    @Bean
    @SingletonScoped
    public IRefreshTokenService
    refreshTokenService()
    {
        return new RefreshTokenService();
    }

    @Bean
    @SingletonScoped
    public PasswordLoginSettings
    passwordLoginSettings(Environment environment)
    {
        return new GraniteSessionDefaults().passwordLoginSettings(environment);
    }

    @Bean
    @SingletonScoped
    public LoginMethods
    loginMethods(PasswordLoginSettings passwordLoginSettings,OktaSettings oktaSettings)
    {
        return new LoginMethods(passwordLoginSettings.isEnabled(),oktaSettings.isEnabled());
    }

    @Bean
    @SingletonScoped
    public OktaSettings
    oktaSettings(Environment environment)
    {
        return new GraniteSessionDefaults().oktaSettings(environment);
    }

    @Bean
    @SingletonScoped
    public IOktaClient
    oktaClient(OktaSettings settings,Environment environment,ResourceLoader loader,Clock clock)
    {
        return new GraniteSessionDefaults().oktaClient(settings,environment,loader,clock);
    }

    @Bean
    @SingletonScoped
    public SessionPurgeJob
    sessionPurgeJob(
        ObjectProvider<ISessionRepository>              repositories,
        ObjectProvider<IOktaLoginTransactionRepository> transactionRepositories,
        ObjectProvider<IPendingLoginRepository>         pendingLoginRepositories,
        ObjectProvider<ISpringUnitOfWorkManager>        unitOfWorkManagers,
        Clock                                           clock,
        Environment                                     environment)
    {
        return
            new GraniteSessionDefaults()
                .sessionPurgeJob(
                    repositories,
                    transactionRepositories,
                    pendingLoginRepositories,
                    unitOfWorkManagers,
                    clock,
                    environment);
    }

    @Bean
    @SingletonScoped
    public IServiceTokenProvider
    serviceTokenProvider(IJwtTokenService jwtTokenService,Clock clock,Environment environment)
    {
        return new GraniteSessionDefaults().serviceTokenProvider(jwtTokenService,clock,environment);
    }

    @Bean
    @SingletonScoped
    public IServiceTokenIssuer
    serviceTokenIssuer(IJwtTokenService jwtTokenService,Environment environment)
    {
        return new GraniteSessionDefaults().serviceTokenIssuer(jwtTokenService,environment);
    }

    @Bean
    @SingletonScoped
    public IClientTokenIssuer
    clientTokenIssuer(
        IJwtTokenService            jwtTokenService,
        IClientCommandServiceClient clientCommandServiceClient,
        Environment                 environment)
    {
        return new GraniteSessionDefaults().clientTokenIssuer(jwtTokenService,clientCommandServiceClient,environment);
    }

    @Bean
    @SingletonScoped
    public IApplicationLoginGate
    applicationLoginGate(Environment environment,ApplicationRolesManager roles)
    {
        return
            new ApplicationLoginGate(
                applications(environment),
                clientAdminApplications(environment),
                graniteLoginGate(environment,roles),
                applicationGates(environment));
    }

    @Bean
    @SingletonScoped
    public RequiredAuthoritiesCheck
    requiredAuthoritiesCheck(Environment environment,ApplicationRolesManager roles)
    {
        return
            new GraniteSessionDefaults()
                .requiredAuthoritiesCheck(
                    environment,
                    applications(environment),
                    application -> applicationRequiredAuthorities(environment,application),
                    roles);
    }

    @Bean
    @SingletonScoped
    public OktaGroupMappingCheck
    oktaGroupMappingCheck(OktaSettings settings,ApplicationRolesManager roles)
    {
        return new OktaGroupMappingCheck(settings,roles);
    }

    @Bean
    @SingletonScoped
    public IUserCommandServiceClient
    userCommandServiceClient(
        ObjectProvider<SslBundles> sslBundles,
        Environment                environment,
        IServiceTokenProvider      serviceTokenProvider)
    {
        return
            new UserCommandServiceClient(
                createClientBuilder(sslBundles,environment,serviceTokenProvider),
                environment.getRequiredProperty("granite.user-command-service.host"));
    }

    @Bean
    @SingletonScoped
    public IUserQueryServiceClient
    userQueryServiceClient(
        ObjectProvider<SslBundles> sslBundles,
        Environment                environment,
        IServiceTokenProvider      serviceTokenProvider)
    {
        return
            new UserQueryServiceClient(
                createClientBuilder(sslBundles,environment,serviceTokenProvider),
                environment.getRequiredProperty("granite.user-query-service.host"));
    }

    @Bean
    @SingletonScoped
    public IClientCommandServiceClient
    clientCommandServiceClient(
        ObjectProvider<SslBundles> sslBundles,
        Environment                environment,
        IServiceTokenProvider      serviceTokenProvider)
    {
        return
            new ClientCommandServiceClient(
                createClientBuilder(sslBundles,environment,serviceTokenProvider),
                environment.getRequiredProperty("granite.client-command-service.host"));
    }

    protected ILoginGate
    graniteLoginGate(Environment environment,ApplicationRolesManager roles)
    {
        return new GraniteSessionDefaults().graniteLoginGate(environment,roles);
    }

    protected List<String>
    applications(Environment environment)
    {
        return new GraniteSessionDefaults().applications(environment,clientAdminApplications(environment));
    }

    protected List<String>
    clientAdminApplications(Environment environment)
    {
        return new GraniteSessionDefaults().clientAdminApplications(environment);
    }

    protected Map<String,ILoginGate>
    applicationGates(Environment environment)
    {
        return
            new GraniteSessionDefaults()
                .applicationGates(
                    applications(environment),
                    application -> applicationRequiredAuthorities(environment,application));
    }

    protected List<String>
    applicationRequiredAuthorities(Environment environment,String application)
    {
        return new GraniteSessionDefaults().applicationRequiredAuthorities(environment,application,clientAdminApplications(environment));
    }

    protected ClientBuilder
    createClientBuilder(
        ObjectProvider<SslBundles> sslBundles,
        Environment                environment,
        IServiceTokenProvider      serviceTokenProvider)
    {
        return new GraniteSessionDefaults().createClientBuilder(sslBundles,environment,serviceTokenProvider);
    }
}

//////////////////////////////////////////////////////////////////////////////
