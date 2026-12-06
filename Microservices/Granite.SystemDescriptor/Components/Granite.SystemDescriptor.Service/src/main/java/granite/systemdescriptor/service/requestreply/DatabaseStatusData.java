//////////////////////////////////////////////////////////////////////////////
// DatabaseStatusData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public
class DatabaseStatusData
    implements Serializable
{
    private String                           name;
    private DatabaseType                     type;
    private ElementState                     state;
    private Integer                          connections;
    private Integer                          maxConnections;
    private List<DatabaseInstanceStatusData> instances;
    private List<ConnectionCountData>        connectionCounts;
    private PoolerStatsData                  pooler;

    public
    DatabaseStatusData()
    {
        name             = null;
        type             = null;
        state            = null;
        connections      = null;
        maxConnections   = null;
        instances        = new ArrayList<>();
        connectionCounts = new ArrayList<>();
        pooler           = null;
    }

    public DatabaseStatusData
    setName(String value)
    {
        name = value;
        return this;
    }

    public DatabaseStatusData
    setType(DatabaseType value)
    {
        type = value;
        return this;
    }

    public DatabaseStatusData
    setState(ElementState value)
    {
        state = value;
        return this;
    }

    public DatabaseStatusData
    setConnections(Integer value)
    {
        connections = value;
        return this;
    }

    public DatabaseStatusData
    setMaxConnections(Integer value)
    {
        maxConnections = value;
        return this;
    }

    public DatabaseStatusData
    setInstances(List<DatabaseInstanceStatusData> value)
    {
        instances = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public DatabaseStatusData
    setConnectionCounts(List<ConnectionCountData> value)
    {
        connectionCounts = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public DatabaseStatusData
    setPooler(PoolerStatsData value)
    {
        pooler = value;
        return this;
    }

    public String
    getName() { return name; }

    public DatabaseType
    getType() { return type; }

    public ElementState
    getState() { return state; }

    public Integer
    getConnections() { return connections; }

    public Integer
    getMaxConnections() { return maxConnections; }

    public List<DatabaseInstanceStatusData>
    getInstances() { return instances; }

    public List<ConnectionCountData>
    getConnectionCounts() { return connectionCounts; }

    public PoolerStatsData
    getPooler() { return pooler; }
}

//////////////////////////////////////////////////////////////////////////////
