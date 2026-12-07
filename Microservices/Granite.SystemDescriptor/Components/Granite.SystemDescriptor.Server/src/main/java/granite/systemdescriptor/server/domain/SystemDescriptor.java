//////////////////////////////////////////////////////////////////////////////
// SystemDescriptor.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import strata.server.core.entity.AbstractEntityAndDomainEventSource;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public
class SystemDescriptor
    extends
        AbstractEntityAndDomainEventSource<
            Long,
            SystemDescriptor,
            ISystemDescriptorEvent,
            ISystemDescriptorEventObserver>
    implements ISystemDescriptorEventSource
{
    private String                  systemKey;
    private String                  environment;
    private Instant                 discovered;
    private boolean                 kubernetes;
    private Set<FrontEndDescriptor> frontends;
    private Set<ServiceDescriptor>  services;
    private Set<DatabaseDescriptor> databases;

    public
    SystemDescriptor()
    {
        super();
        systemKey   = null;
        environment = null;
        discovered  = null;
        kubernetes  = false;
        frontends   = new TreeSet<>();
        services    = new TreeSet<>();
        databases   = new TreeSet<>();
    }

    @Override
    public SystemDescriptor
    setPrimaryId(Long primaryId)
    {
        return super.setPrimaryId(primaryId);
    }

    @Override
    public Long
    getPrimaryId()
    {
        return super.getPrimaryId();
    }

    public SystemDescriptor
    setSystemKey(String value)
    {
        systemKey = value;
        return this;
    }

    public SystemDescriptor
    setEnvironment(String value)
    {
        environment = value;
        return this;
    }

    public SystemDescriptor
    setDiscovered(Instant value)
    {
        discovered = value;
        return this;
    }

    public SystemDescriptor
    setKubernetes(boolean value)
    {
        kubernetes = value;
        return this;
    }

    public SystemDescriptor
    setFrontends(Set<FrontEndDescriptor> value)
    {
        frontends = value == null ? new TreeSet<>() : new TreeSet<>(value);
        return this;
    }

    public SystemDescriptor
    setServices(Set<ServiceDescriptor> value)
    {
        services = value == null ? new TreeSet<>() : new TreeSet<>(value);
        return this;
    }

    public SystemDescriptor
    setDatabases(Set<DatabaseDescriptor> value)
    {
        databases = value == null ? new TreeSet<>() : new TreeSet<>(value);
        return this;
    }

    public boolean
    rediscover(SystemDescriptor current)
    {
        boolean changed =
            !Objects.equals(environment,current.getEnvironment()) ||
            kubernetes != current.isKubernetes() ||
            !same(frontends,current.getFrontends()) ||
            !same(services,current.getServices()) ||
            !same(databases,current.getDatabases());

        discovered = current.getDiscovered();

        if (changed)
        {
            environment = current.getEnvironment();
            kubernetes  = current.isKubernetes();
            setFrontends(current.getFrontends());
            setServices(current.getServices());
            setDatabases(current.getDatabases());
        }

        return changed;
    }

    public Set<String>
    getElementNames()
    {
        Set<String> names = new TreeSet<>();

        frontends.forEach(f -> names.add(f.getName()));
        services.forEach(s -> names.add(s.getName()));
        databases.forEach(d -> names.add(d.getName()));
        return names;
    }

    public Long
    getSystemDescriptorId() { return super.getPrimaryId(); }

    public String
    getSystemKey() { return systemKey; }

    public String
    getEnvironment() { return environment; }

    public Instant
    getDiscovered() { return discovered; }

    public boolean
    isKubernetes() { return kubernetes; }

    public Set<FrontEndDescriptor>
    getFrontends() { return frontends; }

    public Set<ServiceDescriptor>
    getServices() { return services; }

    public Set<DatabaseDescriptor>
    getDatabases() { return databases; }

    public SystemDescriptor
    notifyCreated() { return super.notify(new SystemDescriptorCreated(this)); }

    public SystemDescriptor
    notifyUpdated() { return super.notify(new SystemDescriptorUpdated(this)); }

    public SystemDescriptor
    notifyDestroyed() { return super.notify(new SystemDescriptorDestroyed(this)); }

    private static <T> boolean
    same(Set<T> left,Set<T> right)
    {
        return List.copyOf(left).equals(List.copyOf(right));
    }

    @Override
    protected SystemDescriptor
    getSelf()
    {
        return this;
    }
}

//////////////////////////////////////////////////////////////////////////////
