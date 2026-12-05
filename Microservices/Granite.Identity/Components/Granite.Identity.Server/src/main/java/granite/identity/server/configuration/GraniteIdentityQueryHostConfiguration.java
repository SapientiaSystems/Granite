//////////////////////////////////////////////////////////////////////////////
// GraniteIdentityQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.identity.server.configuration;

import granite.client.server.application.ClientIdGenerator;
import granite.client.server.configuration.GraniteClientQueryModule;
import granite.client.server.platform.JwtCallerSubject;
import granite.foundation.core.configuration.GraniteGroupedQueryHostConfiguration;
import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import granite.foundation.core.security.TwoFactorSettings;
import granite.session.server.configuration.GraniteSessionDefaults;
import granite.session.server.configuration.GraniteSessionQueryModule;
import granite.session.server.configuration.TokenPathRedactingRequestLoggingFilter;
import granite.user.server.application.LoginLockoutPolicy;
import granite.user.server.application.PasswordPolicy;
import granite.user.server.configuration.GraniteUserDefaults;
import granite.user.server.configuration.GraniteUserQueryModule;
import jakarta.persistence.EntityManagerFactory;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.filter.CommonsRequestLoggingFilter;
import strata.foundation.spring.inject.SingletonScoped;

import java.util.Optional;
import java.util.function.Supplier;

@Configuration
@Import({
    GraniteSessionQueryModule.class,
    GraniteUserQueryModule.class,
    GraniteClientQueryModule.class})
public
class GraniteIdentityQueryHostConfiguration
    extends GraniteGroupedQueryHostConfiguration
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
}

//////////////////////////////////////////////////////////////////////////////
