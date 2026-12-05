//////////////////////////////////////////////////////////////////////////////
// GraniteSessionDefaults.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.configuration;

import granite.client.client.requestreply.IClientCommandServiceClient;
import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.GraniteAuthorities;
import granite.foundation.core.security.TwoFactorSettings;
import granite.session.server.application.ApplicationLoginGate;
import granite.session.server.application.CatalogRoleLoginGate;
import granite.session.server.application.ClientTokenIssuer;
import granite.session.server.application.IClientTokenIssuer;
import granite.session.server.application.IJwkSetProvider;
import granite.session.server.application.IJwtTokenService;
import granite.session.server.application.ILoginGate;
import granite.session.server.application.IOktaClient;
import granite.session.server.application.IServiceTokenIssuer;
import granite.session.server.application.IServiceTokenProvider;
import granite.session.server.application.JwkSetProvider;
import granite.session.server.application.JwtTokenService;
import granite.session.server.application.OktaClient;
import granite.session.server.application.OktaRoleAssignment;
import granite.session.server.application.OktaSettings;
import granite.session.server.application.OktaUnmappedGroups;
import granite.session.server.application.PasswordLoginSettings;
import granite.session.server.application.RequiredAuthoritiesCheck;
import granite.session.server.application.RequiredAuthoritiesLoginGate;
import granite.session.server.application.ServiceClientRegistration;
import granite.session.server.application.ServiceTokenIssuer;
import granite.session.server.application.ServiceTokenProvider;
import granite.session.server.domain.IOktaLoginTransactionRepository;
import granite.session.server.domain.IPendingLoginRepository;
import granite.session.server.domain.ISessionRepository;
import granite.session.server.domain.Session;
import granite.session.server.platform.JwtKeyLoader;
import granite.session.server.platform.OktaKeyLoader;
import granite.session.server.platform.ServiceTokenClientRequestFilter;
import granite.session.server.platform.SessionPurgeJob;
import jakarta.persistence.EntityManagerFactory;
import jakarta.ws.rs.client.ClientBuilder;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.core.ResolvableType;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.orm.jpa.EntityManagerFactoryInfo;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;

import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public
class GraniteSessionDefaults
{
    public InitializingBean
    schemaInitializer(EntityManagerFactory factory)
    {
        return
            () ->
                new ResourceDatabasePopulator(new ClassPathResource("schema.sql"))
                    .execute(((EntityManagerFactoryInfo)factory).getDataSource());
    }

    public InitializingBean
    twoFactorStartupLog(TwoFactorSettings settings)
    {
        return
            () ->
                LogManager
                    .getLogger(getClass())
                    .info(
                        "two-factor authentication: {} (exempt users {})",
                        settings.isEnabled() ? "enabled" : "disabled",
                        settings.getExemptUsers());
    }

    public IJwtTokenService
    jwtTokenService(Environment environment,ResourceLoader loader)
    {
        requireExplicitJwtIdentity(environment);

        KeyPair keys =
            new JwtKeyLoader(environment,loader)
                .load(
                    environment.getProperty(
                        "granite.session.jwt.private-key-location",
                        "classpath:jwt-test-private-key.pem"),
                    readPublicKeyLocation(environment));

        return
            new JwtTokenService(
                (RSAPrivateKey)keys.getPrivate(),
                (RSAPublicKey)keys.getPublic(),
                environment.getProperty("granite.session.jwt.issuer","granite-session"),
                readAudience(environment),
                Duration.parse(environment.getProperty("granite.session.jwt.ttl","PT15M")));
    }

    public IJwkSetProvider
    jwkSetProvider(Environment environment,ResourceLoader loader)
    {
        JwtKeyLoader       keyLoader  = new JwtKeyLoader(environment,loader);
        List<RSAPublicKey> publicKeys = new ArrayList<>();
        String             previous   =
            environment.getProperty("granite.session.jwt.previous-public-key-location","");

        publicKeys.add(keyLoader.loadPublic("public-key-location",readPublicKeyLocation(environment)));

        if (!previous.isBlank())
            publicKeys.add(keyLoader.loadPublic("previous-public-key-location",previous));

        return new JwkSetProvider(publicKeys);
    }

    public PasswordLoginSettings
    passwordLoginSettings(Environment environment)
    {
        return
            new PasswordLoginSettings()
                .setEnabled(environment.getProperty("granite.session.login.password.enabled",Boolean.class,true));
    }

    public OktaSettings
    oktaSettings(Environment environment)
    {
        return
            new OktaSettings()
                .setEnabled(environment.getProperty("granite.session.login.okta.enabled",Boolean.class,false))
                .setIssuer(environment.getProperty("granite.session.okta.issuer"))
                .setClientId(environment.getProperty("granite.session.okta.client-id"))
                .setRedirectUri(environment.getProperty("granite.session.okta.redirect-uri"))
                .setRedirectUris(
                    Binder
                        .get(environment)
                        .bind("granite.session.okta.redirect-uris",Bindable.mapOf(String.class,String.class))
                        .orElse(Map.of()))
                .setRoleAssignment(
                    OktaRoleAssignment.valueOf(
                        environment.getProperty("granite.session.okta.role-assignment","ON_CREATE").trim().toUpperCase()))
                .setUnmappedGroups(
                    OktaUnmappedGroups.valueOf(
                        environment.getProperty("granite.session.okta.unmapped-groups","DEFAULT_ROLE").trim().toUpperCase()))
                .setGroupMapping(
                    Binder
                        .get(environment)
                        .bind("granite.session.okta.group-mapping",Bindable.mapOf(String.class,String.class))
                        .orElse(Map.of()))
                .setTransactionTtl(Duration.parse(environment.getProperty("granite.session.okta.transaction-ttl","PT5M")))
                .setDiscoveryCacheTtl(Duration.parse(environment.getProperty("granite.session.okta.discovery-cache-ttl","PT1H")))
                .setClockSkew(Duration.parse(environment.getProperty("granite.session.okta.clock-skew","PT60S")))
                .setHttpTimeout(Duration.parse(environment.getProperty("granite.session.okta.http-timeout","PT5S")));
    }

    public IOktaClient
    oktaClient(OktaSettings settings,Environment environment,ResourceLoader loader,Clock clock)
    {
        return
            new OktaClient(
                settings,
                settings.isEnabled() ? new OktaKeyLoader(environment,loader).load(clock) : null,
                clock);
    }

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
            new SessionPurgeJob(
                repositories,
                transactionRepositories,
                pendingLoginRepositories,
                unitOfWorkManagers,
                clock,
                Duration.parse(environment.getProperty("granite.session.purge.interval","PT15M")),
                environment.getProperty("granite.session.purge.batch-size",Integer.class,500),
                environment.getProperty("granite.session.purge.enabled",Boolean.class,true));
    }

    public IServiceTokenProvider
    serviceTokenProvider(IJwtTokenService jwtTokenService,Clock clock,Environment environment)
    {
        return
            new ServiceTokenProvider(
                jwtTokenService,
                clock,
                environment.getProperty("granite.session.service-token.subject","service:granite-session"),
                Binder
                    .get(environment)
                    .bind("granite.session.service-token.authorities",Bindable.listOf(String.class))
                    .orElse(List.of(GraniteAuthorities.SCOPE_INTERNAL)),
                Duration.parse(environment.getProperty("granite.session.service-token.ttl","PT5M")));
    }

    public IServiceTokenIssuer
    serviceTokenIssuer(IJwtTokenService jwtTokenService,Environment environment)
    {
        Map<String,Map<String,String>>  clients       =
            Binder
                .get(environment)
                .bind(
                    "granite.session.service-clients",
                    Bindable.<Map<String,Map<String,String>>>of(
                        ResolvableType.forClassWithGenerics(
                            Map.class,
                            ResolvableType.forClass(String.class),
                            ResolvableType.forClassWithGenerics(Map.class,String.class,String.class))))
                .orElse(Map.of());
        List<ServiceClientRegistration> registrations = new ArrayList<>();

        for (Map.Entry<String,Map<String,String>> client : clients.entrySet())
        {
            String hash = client.getValue().getOrDefault("secret-sha256","");

            if (hash.isBlank())
            {
                LogManager.getLogger(getClass()).warn("service client {} has no secret hash; ignored",client.getKey());
                continue;
            }

            registrations.add(
                new ServiceClientRegistration(
                    client.getKey(),
                    hash,
                    Duration.parse(client.getValue().getOrDefault("lifetime","PT10M")),
                    Boolean.parseBoolean(client.getValue().getOrDefault("delegation","false"))));
        }

        return new ServiceTokenIssuer(jwtTokenService,registrations);
    }

    public IClientTokenIssuer
    clientTokenIssuer(
        IJwtTokenService            jwtTokenService,
        IClientCommandServiceClient clientCommandServiceClient,
        Environment                 environment)
    {
        Duration lifetime =
            Duration.parse(environment.getProperty("granite.session.client-token.lifetime","PT15M"));

        if (lifetime.isZero() || lifetime.isNegative() || lifetime.compareTo(Duration.ofHours(1)) > 0)
            throw
                new IllegalArgumentException(
                    "granite.session.client-token.lifetime must be positive and at most PT1H");

        Duration verifyTimeout =
            Duration.parse(environment.getProperty("granite.session.client-token.verify-timeout","PT5S"));

        if (verifyTimeout.isZero() || verifyTimeout.isNegative())
            throw
                new IllegalArgumentException(
                    "granite.session.client-token.verify-timeout must be positive");

        return new ClientTokenIssuer(jwtTokenService,clientCommandServiceClient,lifetime,verifyTimeout);
    }

    public ILoginGate
    graniteLoginGate(Environment environment,ApplicationRolesManager roles)
    {
        List<String> required =
            Binder
                .get(environment)
                .bind("granite.session.login.required-authorities",Bindable.listOf(String.class))
                .orElse(List.of());

        for (String authority : required)
            if (authority != null && !authority.isBlank())
                return new RequiredAuthoritiesLoginGate(required);

        return new CatalogRoleLoginGate(roles);
    }

    public List<String>
    applications(Environment environment,List<String> clientAdminApplications)
    {
        List<String> defaults = new ArrayList<>();

        defaults.add(Session.DEFAULT_APPLICATION);
        defaults.addAll(clientAdminApplications);
        return
            Binder
                .get(environment)
                .bind("granite.session.applications",Bindable.listOf(String.class))
                .orElse(defaults);
    }

    public List<String>
    clientAdminApplications(Environment environment)
    {
        List<String> names = new ArrayList<>();

        for (String name : Binder
                               .get(environment)
                               .bind(ApplicationLoginGate.CLIENT_ADMIN_APPLICATIONS_PROPERTY,Bindable.listOf(String.class))
                               .orElse(ApplicationLoginGate.DEFAULT_CLIENT_ADMIN_APPLICATIONS))
            if (name != null && !name.isBlank())
                names.add(name.trim());

        return names.isEmpty() ? ApplicationLoginGate.DEFAULT_CLIENT_ADMIN_APPLICATIONS : names;
    }

    public Map<String,ILoginGate>
    applicationGates(List<String> applications,Function<String,List<String>> requiredAuthorities)
    {
        Map<String,ILoginGate> gates = new LinkedHashMap<>();

        for (String application : applications)
        {
            if ("granite".equals(application))
                continue;

            List<String> required = requiredAuthorities.apply(application);

            if (!required.isEmpty())
                gates.put(application,new RequiredAuthoritiesLoginGate(required));
        }

        return gates;
    }

    public List<String>
    applicationRequiredAuthorities(Environment environment,String application,List<String> clientAdminApplications)
    {
        List<String> configured =
            Binder
                .get(environment)
                .bind(
                    "granite.session.login.applications." + application + ".required-authorities",
                    Bindable.listOf(String.class))
                .orElse(List.of());

        for (String authority : configured)
            if (authority != null && !authority.isBlank())
                return configured;

        return
            clientAdminApplications.contains(application)
                ? List.of(ApplicationRolesManager.CLIENT_ADMIN)
                : List.of();
    }

    public RequiredAuthoritiesCheck
    requiredAuthoritiesCheck(
        Environment                    environment,
        List<String>                   applications,
        Function<String,List<String>>  requiredAuthorities,
        ApplicationRolesManager        roles)
    {
        List<String> required =
            new ArrayList<>(
                Binder
                    .get(environment)
                    .bind("granite.session.login.required-authorities",Bindable.listOf(String.class))
                    .orElse(List.of()));

        for (String application : applications)
            if (!"granite".equals(application))
                required.addAll(requiredAuthorities.apply(application));

        return new RequiredAuthoritiesCheck(required,roles);
    }

    public ClientBuilder
    createClientBuilder(
        ObjectProvider<SslBundles> sslBundles,
        Environment                environment,
        IServiceTokenProvider      serviceTokenProvider)
    {
        ClientBuilder builder =
            ClientBuilder
                .newBuilder()
                .register(new ServiceTokenClientRequestFilter(serviceTokenProvider));
        String        bundle  =
            environment.getProperty("granite.session.user-client.ssl-bundle","");

        if (!bundle.isBlank())
            builder.sslContext(
                sslBundles.getObject().getBundle(bundle).createSslContext());

        return builder;
    }

    private void
    requireExplicitJwtIdentity(Environment environment)
    {
        if (environment.acceptsProfiles(Profiles.of("production"))
            && !(environment.containsProperty("granite.session.jwt.issuer")
                && environment.containsProperty("granite.session.jwt.audience")))
            throw
                new IllegalStateException(
                    "granite.session.jwt.issuer and granite.session.jwt.audience must be set in production");
    }

    private String
    readPublicKeyLocation(Environment environment)
    {
        return
            environment.getProperty(
                "granite.session.jwt.public-key-location",
                "classpath:jwt-test-public-key.pem");
    }

    private List<String>
    readAudience(Environment environment)
    {
        return
            Binder
                .get(environment)
                .bind("granite.session.jwt.audience",Bindable.listOf(String.class))
                .orElse(List.of("granite-services"));
    }
}

//////////////////////////////////////////////////////////////////////////////
