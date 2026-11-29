//////////////////////////////////////////////////////////////////////////////
// GraniteUserCommandServerConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.configuration;

import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.TwoFactorContact;
import granite.user.server.domain.IUserRepository;
import granite.user.server.platform.AuthorityRenamer;
import granite.user.server.platform.CommandPlatformConfiguration;
import granite.user.server.platform.OutboxEventUserEventSender;
import granite.user.server.platform.UserBootstrapper;
import granite.user.service.event.IUserEventSender;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Configuration
@Import({CommandPlatformConfiguration.class})
public
class GraniteUserCommandServerConfiguration
    extends AbstractGraniteUserServerConfiguration
{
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
        ApplicationRolesManager roles)
    {
        boolean enabled = environment.getProperty("granite.user.bootstrap.enabled",Boolean.class,false);

        if (enabled &&
            (!environment.acceptsProfiles(Profiles.of("local","development")) ||
             environment.acceptsProfiles(Profiles.of("test","production"))))
            throw
                new IllegalStateException(
                    "granite.user.bootstrap.enabled=true is permitted only in the 'local' and " +
                    "'development' environments");

        return
            new UserBootstrapper(
                repositories,
                unitOfWorkManagers,
                encoder,
                enabled,
                environment.getProperty("granite.user.bootstrap.user-name",""),
                environment.getProperty("granite.user.bootstrap.password",""),
                roles.expand(
                    new LinkedHashSet<>(
                        Binder
                            .get(environment)
                            .bind("granite.user.bootstrap.authorities",Bindable.listOf(String.class))
                            .orElse(List.of("ROLE_USER")))),
                bootstrapValues(environment));
    }

    protected Map<String,Object>
    bootstrapValues(Environment environment)
    {
        Map<String,Object> values = new LinkedHashMap<>();

        putIfSet(values,TwoFactorContact.EMAIL_KEY,environment.getProperty("granite.user.bootstrap.email"));
        putIfSet(values,TwoFactorContact.PHONE_KEY,environment.getProperty("granite.user.bootstrap.phone"));
        putIfSet(
            values,
            TwoFactorContact.METHOD_KEY,
            environment.getProperty("granite.user.bootstrap.two-factor-method"));
        return values;
    }

    private void
    putIfSet(Map<String,Object> values,String key,String value)
    {
        if (value != null && !value.isBlank())
            values.put(key,value.trim());
    }

    @Bean
    @SingletonScoped
    public AuthorityRenamer
    authorityRenamer(
        ObjectProvider<IUserRepository>          repositories,
        ObjectProvider<ISpringUnitOfWorkManager> unitOfWorkManagers,
        ApplicationRolesManager roles)
    {
        return new AuthorityRenamer(repositories,unitOfWorkManagers,legacyAuthorityRenames(),roles);
    }

    protected Map<String,String>
    legacyAuthorityRenames()
    {
        Map<String,String> renames = new LinkedHashMap<>();

        renames.put("ROLE_Admin","ROLE_ADMIN");
        renames.put("ROLE_Auditor","ROLE_AUDITOR");
        renames.put("ROLE_User","ROLE_USER");
        return renames;
    }

    @Override
    protected String
    getServicePathPattern() { return "/user-command-service/**"; }
}

//////////////////////////////////////////////////////////////////////////////
