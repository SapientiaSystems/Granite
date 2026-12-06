//////////////////////////////////////////////////////////////////////////////
// SystemStatusData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public
class SystemStatusData
    implements Serializable
{
    private Instant                  checked;
    private boolean                  kubernetesAvailable;
    private Integer                  descriptorVersion;
    private ElementState             state;
    private List<String>             appeared;
    private List<String>             disappeared;
    private List<WorkloadStatusData> frontends;
    private List<WorkloadStatusData> services;
    private List<DatabaseStatusData> databases;

    public
    SystemStatusData()
    {
        checked             = null;
        kubernetesAvailable = false;
        descriptorVersion   = null;
        state               = null;
        appeared            = new ArrayList<>();
        disappeared         = new ArrayList<>();
        frontends           = new ArrayList<>();
        services            = new ArrayList<>();
        databases           = new ArrayList<>();
    }

    public SystemStatusData
    setChecked(Instant value)
    {
        checked = value;
        return this;
    }

    public SystemStatusData
    setKubernetesAvailable(boolean value)
    {
        kubernetesAvailable = value;
        return this;
    }

    public SystemStatusData
    setDescriptorVersion(Integer value)
    {
        descriptorVersion = value;
        return this;
    }

    public SystemStatusData
    setState(ElementState value)
    {
        state = value;
        return this;
    }

    public SystemStatusData
    setAppeared(List<String> value)
    {
        appeared = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public SystemStatusData
    setDisappeared(List<String> value)
    {
        disappeared = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public SystemStatusData
    setFrontends(List<WorkloadStatusData> value)
    {
        frontends = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public SystemStatusData
    setServices(List<WorkloadStatusData> value)
    {
        services = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public SystemStatusData
    setDatabases(List<DatabaseStatusData> value)
    {
        databases = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public Instant
    getChecked() { return checked; }

    public boolean
    isKubernetesAvailable() { return kubernetesAvailable; }

    public Integer
    getDescriptorVersion() { return descriptorVersion; }

    public ElementState
    getState() { return state; }

    public List<String>
    getAppeared() { return appeared; }

    public List<String>
    getDisappeared() { return disappeared; }

    public List<WorkloadStatusData>
    getFrontends() { return frontends; }

    public List<WorkloadStatusData>
    getServices() { return services; }

    public List<DatabaseStatusData>
    getDatabases() { return databases; }
}

//////////////////////////////////////////////////////////////////////////////
