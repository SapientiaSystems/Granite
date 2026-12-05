//////////////////////////////////////////////////////////////////////////////
// GraniteUserDefaults.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.configuration;

import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.TwoFactorContact;
import granite.user.server.application.LoginLockoutPolicy;
import granite.user.server.application.PasswordPolicy;
import granite.user.server.domain.IUserRepository;
import granite.user.server.platform.UserBootstrapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;

import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public
class GraniteUserDefaults
{
    public LoginLockoutPolicy
    loginLockoutPolicy(Environment environment)
    {
        return
            new LoginLockoutPolicy(
                environment.getProperty("granite.user.lockout.max-attempts",Integer.class,5),
                Duration.parse(environment.getProperty("granite.user.lockout.duration","PT15M")),
                Clock.systemUTC());
    }

    public PasswordPolicy
    passwordPolicy(Environment environment)
    {
        return
            new PasswordPolicy(
                environment.getProperty("granite.user.password.min-length",Integer.class,8),
                PasswordPolicy.MAX_LENGTH);
    }

    public UserBootstrapper
    userBootstrapper(
        ObjectProvider<IUserRepository>          repositories,
        ObjectProvider<ISpringUnitOfWorkManager> unitOfWorkManagers,
        PasswordEncoder                          encoder,
        Environment                              environment,
        ApplicationRolesManager                  roles,
        Map<String,Object>                       bootstrapValues)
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
                bootstrapValues);
    }

    public Map<String,Object>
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

    public Map<String,String>
    legacyAuthorityRenames()
    {
        Map<String,String> renames = new LinkedHashMap<>();

        renames.put("ROLE_Admin","ROLE_ADMIN");
        renames.put("ROLE_Auditor","ROLE_AUDITOR");
        renames.put("ROLE_User","ROLE_USER");
        return renames;
    }

    private void
    putIfSet(Map<String,Object> values,String key,String value)
    {
        if (value != null && !value.isBlank())
            values.put(key,value.trim());
    }
}

//////////////////////////////////////////////////////////////////////////////
