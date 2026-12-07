//////////////////////////////////////////////////////////////////////////////
// KubernetesInventory.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public
class KubernetesInventory
{
    private boolean                         available;
    private String                          namespace;
    private List<Deployment>                deployments;
    private List<HorizontalPodAutoscaler>   autoscalers;
    private List<Service>                   services;
    private List<Ingress>                   ingresses;
    private List<Pod>                       pods;
    private List<GenericKubernetesResource> clusters;
    private List<GenericKubernetesResource> poolers;

    public
    KubernetesInventory()
    {
        available   = false;
        namespace   = null;
        deployments = new ArrayList<>();
        autoscalers = new ArrayList<>();
        services    = new ArrayList<>();
        ingresses   = new ArrayList<>();
        pods        = new ArrayList<>();
        clusters    = new ArrayList<>();
        poolers     = new ArrayList<>();
    }

    public KubernetesInventory
    setAvailable(boolean value)
    {
        available = value;
        return this;
    }

    public KubernetesInventory
    setNamespace(String value)
    {
        namespace = value;
        return this;
    }

    public KubernetesInventory
    setDeployments(List<Deployment> value)
    {
        deployments = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public KubernetesInventory
    setAutoscalers(List<HorizontalPodAutoscaler> value)
    {
        autoscalers = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public KubernetesInventory
    setServices(List<Service> value)
    {
        services = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public KubernetesInventory
    setIngresses(List<Ingress> value)
    {
        ingresses = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public KubernetesInventory
    setPods(List<Pod> value)
    {
        pods = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public KubernetesInventory
    setClusters(List<GenericKubernetesResource> value)
    {
        clusters = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public KubernetesInventory
    setPoolers(List<GenericKubernetesResource> value)
    {
        poolers = value == null ? new ArrayList<>() : new ArrayList<>(value);
        return this;
    }

    public boolean
    isAvailable() { return available; }

    public String
    getNamespace() { return namespace; }

    public List<Deployment>
    getDeployments() { return deployments; }

    public List<HorizontalPodAutoscaler>
    getAutoscalers() { return autoscalers; }

    public List<Service>
    getServices() { return services; }

    public List<Ingress>
    getIngresses() { return ingresses; }

    public List<Pod>
    getPods() { return pods; }

    public List<GenericKubernetesResource>
    getClusters() { return clusters; }

    public List<GenericKubernetesResource>
    getPoolers() { return poolers; }

    public Optional<Deployment>
    findDeployment(String name)
    {
        return deployments.stream().filter(d -> name.equals(d.getMetadata().getName())).findFirst();
    }

    public Optional<HorizontalPodAutoscaler>
    findAutoscaler(String deployment)
    {
        return
            autoscalers
                .stream()
                .filter(
                    h ->
                        h.getSpec() != null &&
                        h.getSpec().getScaleTargetRef() != null &&
                        "Deployment".equals(h.getSpec().getScaleTargetRef().getKind()) &&
                        deployment.equals(h.getSpec().getScaleTargetRef().getName()))
                .findFirst();
    }

    public List<Pod>
    findPods(Map<String,String> selector)
    {
        if (selector == null || selector.isEmpty())
            return List.of();

        return pods.stream().filter(p -> matches(selector,p.getMetadata().getLabels())).toList();
    }

    public static boolean
    matches(Map<String,String> selector,Map<String,String> labels)
    {
        if (selector == null || selector.isEmpty() || labels == null)
            return false;

        return selector.entrySet().stream().allMatch(e -> e.getValue().equals(labels.get(e.getKey())));
    }
}

//////////////////////////////////////////////////////////////////////////////
