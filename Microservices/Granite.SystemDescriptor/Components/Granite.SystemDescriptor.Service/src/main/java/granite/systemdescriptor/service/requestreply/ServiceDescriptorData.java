//////////////////////////////////////////////////////////////////////////////
// ServiceDescriptorData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public
class ServiceDescriptorData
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
    private ServiceRole        role;
    private Set<String>        hostedServices;
    private boolean            grouped;

    public
    ServiceDescriptorData()
    {
        name           = null;
        displayName    = null;
        deployment     = null;
        image          = null;
        minReplicas    = 0;
        maxReplicas    = 0;
        selector       = new TreeMap<>();
        healthPath     = null;
        port           = 0;
        scheme         = null;
        role           = null;
        hostedServices = new TreeSet<>();
        grouped        = false;
    }

    public ServiceDescriptorData
    setName(String value)
    {
        name = value;
        return this;
    }

    public ServiceDescriptorData
    setDisplayName(String value)
    {
        displayName = value;
        return this;
    }

    public ServiceDescriptorData
    setDeployment(String value)
    {
        deployment = value;
        return this;
    }

    public ServiceDescriptorData
    setImage(String value)
    {
        image = value;
        return this;
    }

    public ServiceDescriptorData
    setMinReplicas(int value)
    {
        minReplicas = value;
        return this;
    }

    public ServiceDescriptorData
    setMaxReplicas(int value)
    {
        maxReplicas = value;
        return this;
    }

    public ServiceDescriptorData
    setSelector(Map<String,String> value)
    {
        selector = value == null ? new TreeMap<>() : new TreeMap<>(value);
        return this;
    }

    public ServiceDescriptorData
    setHealthPath(String value)
    {
        healthPath = value;
        return this;
    }

    public ServiceDescriptorData
    setPort(int value)
    {
        port = value;
        return this;
    }

    public ServiceDescriptorData
    setScheme(String value)
    {
        scheme = value;
        return this;
    }

    public ServiceDescriptorData
    setRole(ServiceRole value)
    {
        role = value;
        return this;
    }

    public ServiceDescriptorData
    setHostedServices(Set<String> value)
    {
        hostedServices = value == null ? new TreeSet<>() : new TreeSet<>(value);
        return this;
    }

    public ServiceDescriptorData
    setGrouped(boolean value)
    {
        grouped = value;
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

    public ServiceRole
    getRole() { return role; }

    public Set<String>
    getHostedServices() { return hostedServices; }

    public boolean
    isGrouped() { return grouped; }
}

//////////////////////////////////////////////////////////////////////////////
