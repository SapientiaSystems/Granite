//////////////////////////////////////////////////////////////////////////////
// DatabaseDescriptorData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;

public
class DatabaseDescriptorData
    implements Serializable
{
    private String         name;
    private String         displayName;
    private DatabaseType   type;
    private String         endpoint;
    private String         database;
    private DatabaseAccess access;
    private int            instances;
    private String         cluster;
    private Integer        maxConnections;

    public
    DatabaseDescriptorData()
    {
        name           = null;
        displayName    = null;
        type           = null;
        endpoint       = null;
        database       = null;
        access         = null;
        instances      = 0;
        cluster        = null;
        maxConnections = null;
    }

    public DatabaseDescriptorData
    setName(String value)
    {
        name = value;
        return this;
    }

    public DatabaseDescriptorData
    setDisplayName(String value)
    {
        displayName = value;
        return this;
    }

    public DatabaseDescriptorData
    setType(DatabaseType value)
    {
        type = value;
        return this;
    }

    public DatabaseDescriptorData
    setEndpoint(String value)
    {
        endpoint = value;
        return this;
    }

    public DatabaseDescriptorData
    setDatabase(String value)
    {
        database = value;
        return this;
    }

    public DatabaseDescriptorData
    setAccess(DatabaseAccess value)
    {
        access = value;
        return this;
    }

    public DatabaseDescriptorData
    setInstances(int value)
    {
        instances = value;
        return this;
    }

    public DatabaseDescriptorData
    setCluster(String value)
    {
        cluster = value;
        return this;
    }

    public DatabaseDescriptorData
    setMaxConnections(Integer value)
    {
        maxConnections = value;
        return this;
    }

    public String
    getName() { return name; }

    public String
    getDisplayName() { return displayName; }

    public DatabaseType
    getType() { return type; }

    public String
    getEndpoint() { return endpoint; }

    public String
    getDatabase() { return database; }

    public DatabaseAccess
    getAccess() { return access; }

    public int
    getInstances() { return instances; }

    public String
    getCluster() { return cluster; }

    public Integer
    getMaxConnections() { return maxConnections; }
}

//////////////////////////////////////////////////////////////////////////////
