//////////////////////////////////////////////////////////////////////////////
// PodStatusData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.time.Instant;

public
class PodStatusData
    implements Serializable
{
    private String       name;
    private String       phase;
    private boolean      ready;
    private int          restarts;
    private Instant      started;
    private String       node;
    private ElementState readiness;

    public
    PodStatusData()
    {
        name      = null;
        phase     = null;
        ready     = false;
        restarts  = 0;
        started   = null;
        node      = null;
        readiness = null;
    }

    public PodStatusData
    setName(String value)
    {
        name = value;
        return this;
    }

    public PodStatusData
    setPhase(String value)
    {
        phase = value;
        return this;
    }

    public PodStatusData
    setReady(boolean value)
    {
        ready = value;
        return this;
    }

    public PodStatusData
    setRestarts(int value)
    {
        restarts = value;
        return this;
    }

    public PodStatusData
    setStarted(Instant value)
    {
        started = value;
        return this;
    }

    public PodStatusData
    setNode(String value)
    {
        node = value;
        return this;
    }

    public PodStatusData
    setReadiness(ElementState value)
    {
        readiness = value;
        return this;
    }

    public String
    getName() { return name; }

    public String
    getPhase() { return phase; }

    public boolean
    isReady() { return ready; }

    public int
    getRestarts() { return restarts; }

    public Instant
    getStarted() { return started; }

    public String
    getNode() { return node; }

    public ElementState
    getReadiness() { return readiness; }
}

//////////////////////////////////////////////////////////////////////////////
