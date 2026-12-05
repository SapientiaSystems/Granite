//////////////////////////////////////////////////////////////////////////////
// GraniteUserQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualQueryHostConfiguration;
import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import granite.foundation.core.security.TwoFactorSettings;
import granite.user.server.application.LoginLockoutPolicy;
import granite.user.server.application.PasswordPolicy;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import strata.foundation.spring.inject.SingletonScoped;

@Configuration
@Import({
    GraniteUserQueryModule.class})
public
class GraniteUserQueryHostConfiguration
    extends GraniteIndividualQueryHostConfiguration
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
    public TwoFactorSettings
    twoFactorSettings(Environment environment)
    {
        return TwoFactorSettings.from(environment);
    }
}

//////////////////////////////////////////////////////////////////////////////
