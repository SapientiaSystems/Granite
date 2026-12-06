//////////////////////////////////////////////////////////////////////////////
// FrontEndDescriptorData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public
class FrontEndDescriptorData
    implements Serializable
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
    FrontEndDescriptorData()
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

    public FrontEndDescriptorData
    setName(String value)
    {
        name = value;
        return this;
    }

    public FrontEndDescriptorData
    setDisplayName(String value)
    {
        displayName = value;
        return this;
    }

    public FrontEndDescriptorData
    setDeployment(String value)
    {
        deployment = value;
        return this;
    }

    public FrontEndDescriptorData
    setImage(String value)
    {
        image = value;
        return this;
    }

    public FrontEndDescriptorData
    setMinReplicas(int value)
    {
        minReplicas = value;
        return this;
    }

    public FrontEndDescriptorData
    setMaxReplicas(int value)
    {
        maxReplicas = value;
        return this;
    }

    public FrontEndDescriptorData
    setSelector(Map<String,String> value)
    {
        selector = value == null ? new TreeMap<>() : new TreeMap<>(value);
        return this;
    }

    public FrontEndDescriptorData
    setHealthPath(String value)
    {
        healthPath = value;
        return this;
    }

    public FrontEndDescriptorData
    setPort(int value)
    {
        port = value;
        return this;
    }

    public FrontEndDescriptorData
    setScheme(String value)
    {
        scheme = value;
        return this;
    }

    public FrontEndDescriptorData
    setApplication(String value)
    {
        application = value;
        return this;
    }

    public FrontEndDescriptorData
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
}

//////////////////////////////////////////////////////////////////////////////
