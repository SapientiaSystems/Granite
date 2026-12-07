//////////////////////////////////////////////////////////////////////////////
// DatabaseInstanceStatusData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;

public
class DatabaseInstanceStatusData
    implements Serializable
{
    private String       pod;
    private InstanceRole role;
    private boolean      ready;
    private Long         lagMs;

    public
    DatabaseInstanceStatusData()
    {
        pod   = null;
        role  = null;
        ready = false;
        lagMs = null;
    }

    public DatabaseInstanceStatusData
    setPod(String value)
    {
        pod = value;
        return this;
    }

    public DatabaseInstanceStatusData
    setRole(InstanceRole value)
    {
        role = value;
        return this;
    }

    public DatabaseInstanceStatusData
    setReady(boolean value)
    {
        ready = value;
        return this;
    }

    public DatabaseInstanceStatusData
    setLagMs(Long value)
    {
        lagMs = value;
        return this;
    }

    public String
    getPod() { return pod; }

    public InstanceRole
    getRole() { return role; }

    public boolean
    isReady() { return ready; }

    public Long
    getLagMs() { return lagMs; }
}

//////////////////////////////////////////////////////////////////////////////
