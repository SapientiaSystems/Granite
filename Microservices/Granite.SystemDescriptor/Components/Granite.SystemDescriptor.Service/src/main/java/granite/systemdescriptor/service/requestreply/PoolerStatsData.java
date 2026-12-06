//////////////////////////////////////////////////////////////////////////////
// PoolerStatsData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;

public
class PoolerStatsData
    implements Serializable
{
    private int clientsActive;
    private int clientsWaiting;
    private int serversActive;
    private int serversIdle;

    public
    PoolerStatsData()
    {
        clientsActive  = 0;
        clientsWaiting = 0;
        serversActive  = 0;
        serversIdle    = 0;
    }

    public PoolerStatsData
    setClientsActive(int value)
    {
        clientsActive = value;
        return this;
    }

    public PoolerStatsData
    setClientsWaiting(int value)
    {
        clientsWaiting = value;
        return this;
    }

    public PoolerStatsData
    setServersActive(int value)
    {
        serversActive = value;
        return this;
    }

    public PoolerStatsData
    setServersIdle(int value)
    {
        serversIdle = value;
        return this;
    }

    public int
    getClientsActive() { return clientsActive; }

    public int
    getClientsWaiting() { return clientsWaiting; }

    public int
    getServersActive() { return serversActive; }

    public int
    getServersIdle() { return serversIdle; }
}

//////////////////////////////////////////////////////////////////////////////
