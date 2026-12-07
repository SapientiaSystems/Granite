//////////////////////////////////////////////////////////////////////////////
// FrontEndDescriptor.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import java.io.Serializable;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public
class FrontEndDescriptor
    implements Serializable,Comparable<FrontEndDescriptor>
{
    private String             name;
    private String             displayName;
    private String             deployment;
    private String             image;
    private int                minReplicas;
    private int                maxReplicas;
    private Map<String,String> selector;
    private String             healthPath;
    private int                port;
    private String             scheme;
    private String             application;
    private Set<String>        hosts;

    public
    FrontEndDescriptor()
    {
        name        = null;
        displayName = null;
        deployment  = null;
        image       = null;
        minReplicas = 0;
        maxReplicas = 0;
        selector    = new TreeMap<>();
        healthPath  = null;
        port        = 0;
        scheme      = null;
        application = null;
        hosts       = new TreeSet<>();
    }

    public FrontEndDescriptor
    setName(String value)
    {
        name = value;
        return this;
    }

    public FrontEndDescriptor
    setDisplayName(String value)
    {
        displayName = value;
        return this;
    }

    public FrontEndDescriptor
    setDeployment(String value)
    {
        deployment = value;
        return this;
    }

    public FrontEndDescriptor
    setImage(String value)
    {
        image = value;
        return this;
    }

    public FrontEndDescriptor
    setMinReplicas(int value)
    {
        minReplicas = value;
        return this;
    }

    public FrontEndDescriptor
    setMaxReplicas(int value)
    {
        maxReplicas = value;
        return this;
    }

    public FrontEndDescriptor
    setSelector(Map<String,String> value)
    {
        selector = value == null ? new TreeMap<>() : new TreeMap<>(value);
        return this;
    }

    public FrontEndDescriptor
    setHealthPath(String value)
    {
        healthPath = value;
        return this;
    }

    public FrontEndDescriptor
    setPort(int value)
    {
        port = value;
        return this;
    }

    public FrontEndDescriptor
    setScheme(String value)
    {
        scheme = value;
        return this;
    }

    public FrontEndDescriptor
    setApplication(String value)
    {
        application = value;
        return this;
    }

    public FrontEndDescriptor
    setHosts(Set<String> value)
    {
        hosts = value == null ? new TreeSet<>() : new TreeSet<>(value);
        return this;
    }

    public String
    getName() { return name; }

    public String
    getDisplayName() { return displayName; }

    public String
    getDeployment() { return deployment; }

    public String
    getImage() { return image; }

    public int
    getMinReplicas() { return minReplicas; }

    public int
    getMaxReplicas() { return maxReplicas; }

    public Map<String,String>
    getSelector() { return selector; }

    public String
    getHealthPath() { return healthPath; }

    public int
    getPort() { return port; }

    public String
    getScheme() { return scheme; }

    public String
    getApplication() { return application; }

    public Set<String>
    getHosts() { return hosts; }

    @Override
    public boolean
    equals(Object other)
    {
        if (this == other)
            return true;

        if (!(other instanceof FrontEndDescriptor that))
            return false;

        return
            Objects.equals(name,that.name) &&
            Objects.equals(displayName,that.displayName) &&
            Objects.equals(deployment,that.deployment) &&
            Objects.equals(image,that.image) &&
            minReplicas == that.minReplicas &&
            maxReplicas == that.maxReplicas &&
            Objects.equals(selector,that.selector) &&
            Objects.equals(healthPath,that.healthPath) &&
            port == that.port &&
            Objects.equals(scheme,that.scheme) &&
            Objects.equals(application,that.application) &&
            Objects.equals(hosts,that.hosts);
    }

    @Override
    public int
    hashCode()
    {
        return Objects.hash(name,displayName,deployment,image,minReplicas,maxReplicas,selector,healthPath,port,scheme,application,hosts);
    }

    @Override
    public int
    compareTo(FrontEndDescriptor other)
    {
        return Objects.toString(name,"").compareTo(Objects.toString(other.name,""));
    }
}

//////////////////////////////////////////////////////////////////////////////
