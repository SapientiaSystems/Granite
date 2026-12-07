//////////////////////////////////////////////////////////////////////////////
// DatabaseDescriptor.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import granite.systemdescriptor.service.requestreply.DatabaseAccess;
import granite.systemdescriptor.service.requestreply.DatabaseType;

import java.io.Serializable;
import java.util.Objects;

public
class DatabaseDescriptor
    implements Serializable,Comparable<DatabaseDescriptor>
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
    DatabaseDescriptor()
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

    public DatabaseDescriptor
    setName(String value)
    {
        name = value;
        return this;
    }

    public DatabaseDescriptor
    setDisplayName(String value)
    {
        displayName = value;
        return this;
    }

    public DatabaseDescriptor
    setType(DatabaseType value)
    {
        type = value;
        return this;
    }

    public DatabaseDescriptor
    setEndpoint(String value)
    {
        endpoint = value;
        return this;
    }

    public DatabaseDescriptor
    setDatabase(String value)
    {
        database = value;
        return this;
    }

    public DatabaseDescriptor
    setAccess(DatabaseAccess value)
    {
        access = value;
        return this;
    }

    public DatabaseDescriptor
    setInstances(int value)
    {
        instances = value;
        return this;
    }

    public DatabaseDescriptor
    setCluster(String value)
    {
        cluster = value;
        return this;
    }

    public DatabaseDescriptor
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

    @Override
    public boolean
    equals(Object other)
    {
        if (this == other)
            return true;

        if (!(other instanceof DatabaseDescriptor that))
            return false;

        return
            Objects.equals(name,that.name) &&
            Objects.equals(displayName,that.displayName) &&
            Objects.equals(type,that.type) &&
            Objects.equals(endpoint,that.endpoint) &&
            Objects.equals(database,that.database) &&
            Objects.equals(access,that.access) &&
            instances == that.instances &&
            Objects.equals(cluster,that.cluster) &&
            Objects.equals(maxConnections,that.maxConnections);
    }

    @Override
    public int
    hashCode()
    {
        return Objects.hash(name,displayName,type,endpoint,database,access,instances,cluster,maxConnections);
    }

    @Override
    public int
    compareTo(DatabaseDescriptor other)
    {
        return Objects.toString(name,"").compareTo(Objects.toString(other.name,""));
    }
}

//////////////////////////////////////////////////////////////////////////////
