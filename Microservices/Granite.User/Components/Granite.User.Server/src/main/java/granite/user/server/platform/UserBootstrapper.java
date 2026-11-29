//////////////////////////////////////////////////////////////////////////////
// UserBootstrapper.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.platform;

import granite.user.server.domain.IUserRepository;
import granite.user.server.domain.User;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import strata.server.spring.inject.RequestAttributeMap;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public
class UserBootstrapper
    implements ApplicationListener<ContextRefreshedEvent>
{
    private final ObjectProvider<IUserRepository>          repositories;
    private final ObjectProvider<ISpringUnitOfWorkManager> unitOfWorkManagers;
    private final PasswordEncoder                          encoder;
    private final boolean                                  enabled;
    private final String                                   userName;
    private final String                                   password;
    private final Set<String>                              authorities;
    private final Map<String,Object>                       values;
    private final Logger                                   logger;
    private boolean                                        done;

    public
    UserBootstrapper(
        ObjectProvider<IUserRepository>          repositories,
        ObjectProvider<ISpringUnitOfWorkManager> unitOfWorkManagers,
        PasswordEncoder                          encoder,
        boolean                                  enabled,
        String                                   userName,
        String                                   password,
        Set<String>                              authorities)
    {
        this(repositories,unitOfWorkManagers,encoder,enabled,userName,password,authorities,Map.of());
    }

    public
    UserBootstrapper(
        ObjectProvider<IUserRepository>          repositories,
        ObjectProvider<ISpringUnitOfWorkManager> unitOfWorkManagers,
        PasswordEncoder                          encoder,
        boolean                                  enabled,
        String                                   userName,
        String                                   password,
        Set<String>                              authorities,
        Map<String,Object>                       values)
    {
        this.repositories       = Objects.requireNonNull(repositories,"repositories");
        this.unitOfWorkManagers = Objects.requireNonNull(unitOfWorkManagers,"unitOfWorkManagers");
        this.encoder            = Objects.requireNonNull(encoder,"encoder");
        this.enabled            = enabled;
        this.userName           = userName;
        this.password           = password;
        this.authorities        = new LinkedHashSet<>(authorities);
        this.values             = new LinkedHashMap<>(values);
        this.logger             = LogManager.getLogger(UserBootstrapper.class);
        this.done               = false;
    }

    @Override
    public synchronized void
    onApplicationEvent(ContextRefreshedEvent event)
    {
        if (done)
            return;

        done = true;
        bootstrap();
    }

    public boolean
    bootstrap()
    {
        if (!enabled)
            return false;

        if (userName == null || userName.isBlank() || password == null || password.isBlank())
        {
            logger.warn("bootstrap user skipped: user name or password not configured");
            return false;
        }

        boolean bound = RequestContextHolder.getRequestAttributes() == null;

        if (bound)
            RequestContextHolder.setRequestAttributes(new RequestAttributeMap());

        try
        {
            return
                Boolean.TRUE.equals(
                    new TransactionTemplate(unitOfWorkManagers.getObject())
                        .execute(status -> createIfAbsent(repositories.getObject())));
        }
        finally
        {
            if (bound)
                RequestContextHolder.resetRequestAttributes();
        }
    }

    public boolean
    isEnabled() { return enabled; }

    private boolean
    createIfAbsent(IUserRepository repository)
    {
        var existing = repository.findByUserName(userName);

        if (existing.isPresent())
        {
            logger.info("bootstrap user '{}' already exists",userName);
            addMissingValues(repository,existing.get());
            return false;
        }

        User user =
            new User()
                .setUserName(userName)
                .setPassword(encoder.encode(password))
                .setAuthorities(new LinkedHashSet<>(authorities));

        for (Map.Entry<String,Object> entry : values.entrySet())
            user.setValue(entry.getKey(),entry.getValue());

        repository.save(user);
        logger.info("bootstrap user '{}' created with {}",userName,authorities);
        return true;
    }

    private void
    addMissingValues(IUserRepository repository,User user)
    {
        boolean changed = false;

        for (Map.Entry<String,Object> entry : values.entrySet())
            if (!user.getValues().containsKey(entry.getKey()))
            {
                user.setValue(entry.getKey(),entry.getValue());
                changed = true;
            }

        if (changed)
        {
            repository.save(user);
            logger.info("bootstrap user '{}' given its configured values {}",userName,values.keySet());
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
