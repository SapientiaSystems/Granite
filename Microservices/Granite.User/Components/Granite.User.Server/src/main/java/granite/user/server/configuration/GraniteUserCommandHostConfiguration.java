//////////////////////////////////////////////////////////////////////////////
// GraniteUserCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualCommandHostConfiguration;
import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import granite.foundation.core.security.TwoFactorSettings;
import granite.user.server.application.LoginLockoutPolicy;
import granite.user.server.application.PasswordPolicy;
import granite.user.server.domain.IUserRepository;
import granite.user.server.platform.AuthorityRenamer;
import granite.user.server.platform.OutboxEventUserEventSender;
import granite.user.server.platform.UserBootstrapper;
import granite.user.service.event.IUserEventSender;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;

import java.util.Map;

@Configuration
@Import({
    GraniteUserCommandModule.class})
public
class GraniteUserCommandHostConfiguration
    extends GraniteIndividualCommandHostConfiguration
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
}

//////////////////////////////////////////////////////////////////////////////
