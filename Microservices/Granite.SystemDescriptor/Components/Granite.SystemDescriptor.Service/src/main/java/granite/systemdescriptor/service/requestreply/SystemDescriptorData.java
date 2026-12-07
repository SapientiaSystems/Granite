//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public
class SystemDescriptorData
    implements Serializable
{
    private Long                         systemDescriptorId;
    private String                       systemKey;
    private String                       environment;
    private Instant                      discovered;
    private boolean                      kubernetes;
    private Integer                      version;
    private List<FrontEndDescriptorData> frontends;
    private List<ServiceDescriptorData>  services;
    private List<DatabaseDescriptorData> databases;

    public
    SystemDescriptorData()
    {
        systemDescriptorId = null;
        systemKey          = null;
        environment        = null;
        discovered         = null;
        kubernetes         = false;
        version            = null;
        frontends          = new ArrayList<>();
        services           = new ArrayList<>();
        databases          = new ArrayList<>();
    }

    public SystemDescriptorData
    setSystemDescriptorId(Long value)
    {
        systemDescriptorId = value;
        return this;
    }

    public SystemDescriptorData
    setSystemKey(String value)
    {
        systemKey = value;
        return this;
    }

    public SystemDescriptorData
    setEnvironment(String value)
    {
        environment = value;
        return this;
    }

    public SystemDescriptorData
    setDiscovered(Instant value)
    {
        discovered = value;
        return this;
    }

    public SystemDescriptorData
    setKubernetes(boolean value)
    {
        kubernetes = value;
        return this;
    }

    public SystemDescriptorData
    setVersion(Integer value)
    {
        version = value;
        return this;
    }

    public SystemDescriptorData
    setFrontends(List<FrontEndDescriptorData> value)
    {
        frontends = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public SystemDescriptorData
    setServices(List<ServiceDescriptorData> value)
    {
        services = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public SystemDescriptorData
    setDatabases(List<DatabaseDescriptorData> value)
    {
        databases = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public Long
    getSystemDescriptorId() { return systemDescriptorId; }

    public String
    getSystemKey() { return systemKey; }

    public String
    getEnvironment() { return environment; }

    public Instant
    getDiscovered() { return discovered; }

    public boolean
    isKubernetes() { return kubernetes; }

    public Integer
    getVersion() { return version; }

    public List<FrontEndDescriptorData>
    getFrontends() { return frontends; }

    public List<ServiceDescriptorData>
    getServices() { return services; }

    public List<DatabaseDescriptorData>
    getDatabases() { return databases; }
}

//////////////////////////////////////////////////////////////////////////////
