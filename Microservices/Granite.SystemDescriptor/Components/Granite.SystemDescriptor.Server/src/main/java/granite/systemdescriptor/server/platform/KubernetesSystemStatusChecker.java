//////////////////////////////////////////////////////////////////////////////
// KubernetesSystemStatusChecker.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.application.ISystemStatusChecker;
import granite.systemdescriptor.server.domain.DatabaseDescriptor;
import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.requestreply.DatabaseType;
import granite.systemdescriptor.service.requestreply.SystemStatusData;
import io.fabric8.kubernetes.api.model.Pod;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

public
class KubernetesSystemStatusChecker
    implements ISystemStatusChecker
{
    private final IKubernetesInventoryReader reader;
    private final SystemDescriptorAssembler  descriptorAssembler;
    private final SystemStatusAssembler      statusAssembler;
    private final IMetricsReader             metricsReader;
    private final IExternalDatabaseProbe     probe;
    private final SystemDescriptorSettings   settings;

    public
    KubernetesSystemStatusChecker(
        IKubernetesInventoryReader r,
        SystemDescriptorAssembler  da,
        SystemStatusAssembler      sa,
        IMetricsReader             m,
        IExternalDatabaseProbe     p,
        SystemDescriptorSettings   s)
    {
        reader              = r;
        descriptorAssembler = da;
        statusAssembler     = sa;
        metricsReader       = m;
        probe               = p;
        settings            = s;
    }

    @Override
    public SystemStatusData
    check(SystemDescriptor snapshot)
    {
        KubernetesInventory inventory = reader.read();
        SystemDescriptor    live      = descriptorAssembler.assemble(inventory);

        return statusAssembler.assemble(snapshot,inventory,live,readMetrics(snapshot,inventory),probe::probe);
    }

    private Map<String,Optional<List<MetricSample>>>
    readMetrics(SystemDescriptor snapshot,KubernetesInventory inventory)
    {
        Map<String,CompletableFuture<Optional<List<MetricSample>>>> pending = new TreeMap<>();
        Map<String,Optional<List<MetricSample>>>                    result  = new TreeMap<>();

        if (!inventory.isAvailable())
            return result;

        for (DatabaseDescriptor database : snapshot.getDatabases())
        {
            if (database.getType() == DatabaseType.CNPG_CLUSTER)
                request(pending,inventory.findPods(Map.of(SystemStatusAssembler.CLUSTER_LABEL,database.getName(),SystemStatusAssembler.POD_ROLE_LABEL,"instance")),settings.getInstanceMetricsPort());

            if (database.getType() == DatabaseType.POOLER && database.getCluster() != null)
                request(pending,inventory.findPods(Map.of(SystemStatusAssembler.POOLER_LABEL,database.getName())),settings.getPoolerMetricsPort());
        }

        CompletableFuture.allOf(pending.values().toArray(CompletableFuture[]::new)).join();
        pending.forEach((name,future) -> result.put(name,future.join()));
        return result;
    }

    private void
    request(Map<String,CompletableFuture<Optional<List<MetricSample>>>> pending,List<Pod> pods,int port)
    {
        for (Pod pod : pods)
            pending.put(
                pod.getMetadata().getName(),
                metricsReader.read(pod.getStatus() == null ? null : pod.getStatus().getPodIP(),port));
    }
}

//////////////////////////////////////////////////////////////////////////////
