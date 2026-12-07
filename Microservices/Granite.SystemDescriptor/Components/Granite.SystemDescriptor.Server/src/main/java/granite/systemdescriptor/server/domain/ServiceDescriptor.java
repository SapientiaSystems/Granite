//////////////////////////////////////////////////////////////////////////////
// ServiceDescriptor.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import granite.systemdescriptor.service.requestreply.ServiceRole;

import java.io.Serializable;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public
class ServiceDescriptor
    implements Serializable,Comparable<ServiceDescriptor>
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
    ServiceDescriptor()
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

    public ServiceDescriptor
    setName(String value)
    {
        name = value;
        return this;
    }

    public ServiceDescriptor
    setDisplayName(String value)
    {
        displayName = value;
        return this;
    }

    public ServiceDescriptor
    setDeployment(String value)
    {
        deployment = value;
        return this;
    }

    public ServiceDescriptor
    setImage(String value)
    {
        image = value;
        return this;
    }

    public ServiceDescriptor
    setMinReplicas(int value)
    {
        minReplicas = value;
        return this;
    }

    public ServiceDescriptor
    setMaxReplicas(int value)
    {
        maxReplicas = value;
        return this;
    }

    public ServiceDescriptor
    setSelector(Map<String,String> value)
    {
        selector = value == null ? new TreeMap<>() : new TreeMap<>(value);
        return this;
    }

    public ServiceDescriptor
    setHealthPath(String value)
    {
        healthPath = value;
        return this;
    }

    public ServiceDescriptor
    setPort(int value)
    {
        port = value;
        return this;
    }

    public ServiceDescriptor
    setScheme(String value)
    {
        scheme = value;
        return this;
    }

    public ServiceDescriptor
    setRole(ServiceRole value)
    {
        role = value;
        return this;
    }

    public ServiceDescriptor
    setHostedServices(Set<String> value)
    {
        hostedServices = value == null ? new TreeSet<>() : new TreeSet<>(value);
        return this;
    }

    public ServiceDescriptor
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

    @Override
    public boolean
    equals(Object other)
    {
        if (this == other)
            return true;

        if (!(other instanceof ServiceDescriptor that))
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
            Objects.equals(role,that.role) &&
            Objects.equals(hostedServices,that.hostedServices) &&
            grouped == that.grouped;
    }

    @Override
    public int
    hashCode()
    {
        return Objects.hash(name,displayName,deployment,image,minReplicas,maxReplicas,selector,healthPath,port,scheme,role,hostedServices,grouped);
    }

    @Override
    public int
    compareTo(ServiceDescriptor other)
    {
        return Objects.toString(name,"").compareTo(Objects.toString(other.name,""));
    }
}

//////////////////////////////////////////////////////////////////////////////
