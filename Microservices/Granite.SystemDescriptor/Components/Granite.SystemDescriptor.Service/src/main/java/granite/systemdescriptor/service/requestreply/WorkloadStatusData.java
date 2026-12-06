//////////////////////////////////////////////////////////////////////////////
// WorkloadStatusData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public
class WorkloadStatusData
    implements Serializable
{
    private String              name;
    private ElementState        state;
    private int                 minReplicas;
    private int                 maxReplicas;
    private int                 desired;
    private int                 current;
    private int                 ready;
    private List<PodStatusData> pods;

    public
    WorkloadStatusData()
    {
        name        = null;
        state       = null;
        minReplicas = 0;
        maxReplicas = 0;
        desired     = 0;
        current     = 0;
        ready       = 0;
        pods        = new ArrayList<>();
    }

    public WorkloadStatusData
    setName(String value)
    {
        name = value;
        return this;
    }

    public WorkloadStatusData
    setState(ElementState value)
    {
        state = value;
        return this;
    }

    public WorkloadStatusData
    setMinReplicas(int value)
    {
        minReplicas = value;
        return this;
    }

    public WorkloadStatusData
    setMaxReplicas(int value)
    {
        maxReplicas = value;
        return this;
    }

    public WorkloadStatusData
    setDesired(int value)
    {
        desired = value;
        return this;
    }

    public WorkloadStatusData
    setCurrent(int value)
    {
        current = value;
        return this;
    }

    public WorkloadStatusData
    setReady(int value)
    {
        ready = value;
        return this;
    }

    public WorkloadStatusData
    setPods(List<PodStatusData> value)
    {
        pods = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public String
    getName() { return name; }

    public ElementState
    getState() { return state; }

    public int
    getMinReplicas() { return minReplicas; }

    public int
    getMaxReplicas() { return maxReplicas; }

    public int
    getDesired() { return desired; }

    public int
    getCurrent() { return current; }

    public int
    getReady() { return ready; }

    public List<PodStatusData>
    getPods() { return pods; }
}

//////////////////////////////////////////////////////////////////////////////
