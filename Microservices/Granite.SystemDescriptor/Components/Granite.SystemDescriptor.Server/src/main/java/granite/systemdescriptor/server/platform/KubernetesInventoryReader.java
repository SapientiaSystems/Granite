//////////////////////////////////////////////////////////////////////////////
// KubernetesInventoryReader.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.ConfigBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import io.fabric8.kubernetes.client.KubernetesClientException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public
class KubernetesInventoryReader
    implements IKubernetesInventoryReader,AutoCloseable
{
    private static final String CNPG_API_VERSION = "postgresql.cnpg.io/v1";

    private final SystemDescriptorSettings settings;
    private final KubernetesClient         client;
    private final String                   namespace;
    private final Logger                   logger;

    public
    KubernetesInventoryReader(SystemDescriptorSettings s)
    {
        settings  = s;
        logger    = LogManager.getLogger(KubernetesInventoryReader.class);
        client    = settings.isKubernetesEnabled() ? createClient(settings) : null;
        namespace = resolveNamespace();
    }

    @Override
    public String
    getNamespace()
    {
        return namespace;
    }

    @Override
    public KubernetesInventory
    read()
    {
        KubernetesInventory inventory = new KubernetesInventory().setNamespace(namespace);

        if (client == null)
            return inventory;

        try
        {
            return
                inventory
                    .setDeployments(client.apps().deployments().inNamespace(namespace).list().getItems())
                    .setAutoscalers(client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(namespace).list().getItems())
                    .setServices(client.services().inNamespace(namespace).list().getItems())
                    .setIngresses(client.network().v1().ingresses().inNamespace(namespace).list().getItems())
                    .setPods(client.pods().inNamespace(namespace).list().getItems())
                    .setClusters(optional(() -> list("Cluster")))
                    .setPoolers(optional(() -> list("Pooler")))
                    .setAvailable(true);
        }
        catch (RuntimeException e)
        {
            logger.warn("Kubernetes API unavailable: {}",e.getMessage());
            return new KubernetesInventory().setNamespace(namespace);
        }
    }

    public Optional<Pod>
    findPod(String name)
    {
        if (client == null || name == null || name.isEmpty())
            return Optional.empty();

        return Optional.ofNullable(client.pods().inNamespace(namespace).withName(name).get());
    }

    public String
    readLog(String pod,String container,boolean previous,String sinceTime,int tailLines)
    {
        if (client == null)
            throw new IllegalStateException("Kubernetes is unavailable");

        var log = client.pods().inNamespace(namespace).withName(pod).inContainer(container).usingTimestamps();

        return
            sinceTime != null
                ? log.sinceTime(sinceTime).tailingLines(tailLines).getLog(previous)
                : log.tailingLines(tailLines).getLog(previous);
    }

    @Override
    public void
    close()
    {
        if (client != null)
            client.close();
    }

    private List<GenericKubernetesResource>
    list(String kind)
    {
        return client.genericKubernetesResources(CNPG_API_VERSION,kind).inNamespace(namespace).list().getItems();
    }

    private List<GenericKubernetesResource>
    optional(Supplier<List<GenericKubernetesResource>> supplier)
    {
        try
        {
            return supplier.get();
        }
        catch (KubernetesClientException e)
        {
            logger.debug("CloudNativePG resources unavailable: {}",e.getMessage());
            return List.of();
        }
    }

    private String
    resolveNamespace()
    {
        if (settings.getNamespace() != null)
            return settings.getNamespace();

        if (client != null && client.getNamespace() != null)
            return client.getNamespace();

        return "default";
    }

    private static KubernetesClient
    createClient(SystemDescriptorSettings settings)
    {
        int    timeout = (int)settings.getTimeout().toMillis();
        Config config =
            new ConfigBuilder(Config.autoConfigure(null))
                .withRequestRetryBackoffLimit(0)
                .withConnectionTimeout(timeout)
                .withRequestTimeout(timeout * 3)
                .build();

        return new KubernetesClientBuilder().withConfig(config).build();
    }
}

//////////////////////////////////////////////////////////////////////////////
