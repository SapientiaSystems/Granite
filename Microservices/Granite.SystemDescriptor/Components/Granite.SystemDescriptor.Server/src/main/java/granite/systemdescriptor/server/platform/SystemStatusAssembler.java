//////////////////////////////////////////////////////////////////////////////
// SystemStatusAssembler.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.domain.DatabaseDescriptor;
import granite.systemdescriptor.server.domain.FrontEndDescriptor;
import granite.systemdescriptor.server.domain.ServiceDescriptor;
import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.requestreply.ConnectionCountData;
import granite.systemdescriptor.service.requestreply.DatabaseInstanceStatusData;
import granite.systemdescriptor.service.requestreply.DatabaseStatusData;
import granite.systemdescriptor.service.requestreply.DatabaseType;
import granite.systemdescriptor.service.requestreply.ElementState;
import granite.systemdescriptor.service.requestreply.InstanceRole;
import granite.systemdescriptor.service.requestreply.PodStatusData;
import granite.systemdescriptor.service.requestreply.PoolerStatsData;
import granite.systemdescriptor.service.requestreply.SystemStatusData;
import granite.systemdescriptor.service.requestreply.WorkloadStatusData;
import io.fabric8.kubernetes.api.model.ContainerStatus;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

public
class SystemStatusAssembler
{
    public static final String CLUSTER_LABEL       = "cnpg.io/cluster";
    public static final String POD_ROLE_LABEL      = "cnpg.io/podRole";
    public static final String INSTANCE_ROLE_LABEL = "cnpg.io/instanceRole";
    public static final String POOLER_LABEL        = "cnpg.io/poolerName";

    private final Clock clock;

    public
    SystemStatusAssembler(Clock c)
    {
        clock = c;
    }

    public SystemStatusData
    assemble(
        SystemDescriptor                                snapshot,
        KubernetesInventory                             inventory,
        SystemDescriptor                                live,
        Map<String,Optional<List<MetricSample>>>        metrics,
        Function<DatabaseDescriptor,DatabaseStatusData> probe)
    {
        List<WorkloadStatusData> frontends = new ArrayList<>();
        List<WorkloadStatusData> services  = new ArrayList<>();
        List<DatabaseStatusData> databases = new ArrayList<>();

        if (inventory.isAvailable())
        {
            for (FrontEndDescriptor frontend : snapshot.getFrontends())
                frontends.add(workload(frontend.getName(),frontend.getDeployment(),frontend.getSelector(),frontend.getMinReplicas(),frontend.getMaxReplicas(),inventory));

            for (ServiceDescriptor service : snapshot.getServices())
                services.add(workload(service.getName(),service.getDeployment(),service.getSelector(),service.getMinReplicas(),service.getMaxReplicas(),inventory));
        }

        for (DatabaseDescriptor database : snapshot.getDatabases())
            databases.add(database(database,inventory,metrics,probe));

        Set<String> snapshotNames = snapshot.getElementNames();
        Set<String> liveNames     = live.getElementNames();

        return
            new SystemStatusData()
                .setChecked(Instant.now(clock))
                .setKubernetesAvailable(inventory.isAvailable())
                .setDescriptorVersion(snapshot.getVersion())
                .setFrontends(frontends)
                .setServices(services)
                .setDatabases(databases)
                .setAppeared(inventory.isAvailable() ? difference(liveNames,snapshotNames) : List.of())
                .setDisappeared(inventory.isAvailable() ? difference(snapshotNames,liveNames) : List.of())
                .setState(rollUp(frontends,services,databases));
    }

    public static ElementState
    rollUp(List<WorkloadStatusData> frontends,List<WorkloadStatusData> services,List<DatabaseStatusData> databases)
    {
        List<ElementState> states = new ArrayList<>();

        frontends.forEach(f -> states.add(f.getState()));
        services.forEach(s -> states.add(s.getState()));
        databases.forEach(d -> states.add(d.getState()));

        if (states.isEmpty() || states.stream().allMatch(s -> s == ElementState.UNKNOWN))
            return ElementState.UNKNOWN;

        if (states.stream().allMatch(s -> s == ElementState.UP))
            return ElementState.UP;

        if (states.stream().allMatch(s -> s == ElementState.DOWN))
            return ElementState.DOWN;

        return ElementState.DEGRADED;
    }

    private WorkloadStatusData
    workload(String name,String deploymentName,Map<String,String> selector,int min,int max,KubernetesInventory inventory)
    {
        Optional<Deployment>              deployment = inventory.findDeployment(deploymentName);
        Optional<HorizontalPodAutoscaler> autoscaler = inventory.findAutoscaler(deploymentName);
        List<PodStatusData>               pods       =
            inventory
                .findPods(selector)
                .stream()
                .map(this::pod)
                .sorted(Comparator.comparing(PodStatusData::getName))
                .collect(Collectors.toList());
        int                               desired    = deployment.map(d -> d.getSpec().getReplicas() == null ? 1 : d.getSpec().getReplicas()).orElse(0);
        int                               current    = deployment.map(d -> value(d.getStatus() == null ? null : d.getStatus().getReplicas())).orElse(0);
        int                               ready      = deployment.map(d -> value(d.getStatus() == null ? null : d.getStatus().getReadyReplicas())).orElse(0);

        return
            new WorkloadStatusData()
                .setName(name)
                .setMinReplicas(autoscaler.map(h -> h.getSpec().getMinReplicas() == null ? 1 : h.getSpec().getMinReplicas()).orElse(min))
                .setMaxReplicas(autoscaler.map(h -> h.getSpec().getMaxReplicas()).orElse(max))
                .setDesired(desired)
                .setCurrent(current)
                .setReady(ready)
                .setPods(pods)
                .setState(
                    deployment.isEmpty() || ready == 0
                        ? ElementState.DOWN
                        : ready < Math.max(desired,1) ? ElementState.DEGRADED : ElementState.UP);
    }

    private PodStatusData
    pod(Pod pod)
    {
        boolean ready    = isReady(pod);
        String  phase    = pod.getStatus() == null ? null : pod.getStatus().getPhase();
        int     restarts =
            pod.getStatus() == null || pod.getStatus().getContainerStatuses() == null
                ? 0
                : pod.getStatus().getContainerStatuses().stream().map(ContainerStatus::getRestartCount).mapToInt(SystemStatusAssembler::value).sum();

        return
            new PodStatusData()
                .setName(pod.getMetadata().getName())
                .setPhase(phase)
                .setReady(ready)
                .setRestarts(restarts)
                .setStarted(pod.getStatus() == null || pod.getStatus().getStartTime() == null ? null : Instant.parse(pod.getStatus().getStartTime()))
                .setNode(pod.getSpec() == null ? null : pod.getSpec().getNodeName())
                .setReadiness(
                    ready
                        ? ElementState.UP
                        : "Pending".equals(phase) ? ElementState.UNKNOWN : ElementState.DOWN);
    }

    private DatabaseStatusData
    database(
        DatabaseDescriptor                              database,
        KubernetesInventory                             inventory,
        Map<String,Optional<List<MetricSample>>>        metrics,
        Function<DatabaseDescriptor,DatabaseStatusData> probe)
    {
        if (database.getType() == DatabaseType.EXTERNAL)
            return probe.apply(database);

        if (!inventory.isAvailable())
            return
                new DatabaseStatusData()
                    .setName(database.getName())
                    .setType(database.getType())
                    .setState(ElementState.UNKNOWN)
                    .setMaxConnections(database.getMaxConnections());

        return
            database.getType() == DatabaseType.CNPG_CLUSTER
                ? cluster(database,inventory,metrics)
                : pooler(database,inventory,metrics);
    }

    private DatabaseStatusData
    cluster(DatabaseDescriptor database,KubernetesInventory inventory,Map<String,Optional<List<MetricSample>>> metrics)
    {
        List<Pod>                        pods      = inventory.findPods(Map.of(CLUSTER_LABEL,database.getName(),POD_ROLE_LABEL,"instance"));
        List<DatabaseInstanceStatusData> instances = new ArrayList<>();
        Map<String,ConnectionCountData>  counts    = new TreeMap<>();
        Integer                          maximum   = database.getMaxConnections();
        boolean                          measured  = false;

        for (Pod pod : pods.stream().sorted(Comparator.comparing(p -> p.getMetadata().getName())).toList())
        {
            String                       name    = pod.getMetadata().getName();
            boolean                      primary = "primary".equals(label(pod,INSTANCE_ROLE_LABEL));
            Optional<List<MetricSample>> samples = metrics.getOrDefault(name,Optional.empty());
            Long                         lag     = null;

            if (samples.isPresent())
            {
                measured = true;

                for (MetricSample sample : samples.get())
                {
                    if (sample.getName().equals("cnpg_backends_total") && sample.getValue() > 0)
                        count(counts,sample);

                    if (sample.getName().equals("cnpg_pg_replication_lag") && !primary)
                        lag = Math.round(sample.getValue() * 1000);

                    if (sample.getName().equals("cnpg_pg_settings_setting") && sample.getLabel("name").equals("max_connections") && primary)
                        maximum = (int)sample.getValue();
                }
            }

            instances.add(
                new DatabaseInstanceStatusData()
                    .setPod(name)
                    .setRole(primary ? InstanceRole.PRIMARY : InstanceRole.REPLICA)
                    .setReady(isReady(pod))
                    .setLagMs(lag));
        }

        long    readyCount   = instances.stream().filter(DatabaseInstanceStatusData::isReady).count();
        boolean primaryReady = instances.stream().anyMatch(i -> i.getRole() == InstanceRole.PRIMARY && i.isReady());
        List<ConnectionCountData> connectionCounts =
            counts.values().stream().sorted(Comparator.comparing(ConnectionCountData::getCount).reversed()).collect(Collectors.toList());

        return
            new DatabaseStatusData()
                .setName(database.getName())
                .setType(database.getType())
                .setInstances(instances)
                .setConnectionCounts(connectionCounts)
                .setConnections(measured ? connectionCounts.stream().mapToInt(ConnectionCountData::getCount).sum() : null)
                .setMaxConnections(maximum)
                .setState(
                    !primaryReady
                        ? ElementState.DOWN
                        : readyCount < Math.max(database.getInstances(),1) ? ElementState.DEGRADED : ElementState.UP);
    }

    private DatabaseStatusData
    pooler(DatabaseDescriptor database,KubernetesInventory inventory,Map<String,Optional<List<MetricSample>>> metrics)
    {
        List<Pod>                        pods      =
            database.getCluster() == null
                ? inventory.findPods(Map.of("app",database.getName()))
                : inventory.findPods(Map.of(POOLER_LABEL,database.getName()));
        List<DatabaseInstanceStatusData> instances = new ArrayList<>();
        PoolerStatsData                  stats     = new PoolerStatsData();
        boolean                          measured  = false;

        for (Pod pod : pods.stream().sorted(Comparator.comparing(p -> p.getMetadata().getName())).toList())
        {
            Optional<List<MetricSample>> samples = metrics.getOrDefault(pod.getMetadata().getName(),Optional.empty());

            if (samples.isPresent())
            {
                measured = true;

                for (MetricSample sample : samples.get())
                {
                    if (database.getDatabase() != null && !database.getDatabase().equals(sample.getLabel("database")))
                        continue;

                    int value = (int)sample.getValue();

                    switch (sample.getName())
                    {
                        case "cnpg_pgbouncer_pools_cl_active"  -> stats.setClientsActive(stats.getClientsActive() + value);
                        case "cnpg_pgbouncer_pools_cl_waiting" -> stats.setClientsWaiting(stats.getClientsWaiting() + value);
                        case "cnpg_pgbouncer_pools_sv_active"  -> stats.setServersActive(stats.getServersActive() + value);
                        case "cnpg_pgbouncer_pools_sv_idle"    -> stats.setServersIdle(stats.getServersIdle() + value);
                        default                                -> { }
                    }
                }
            }

            instances.add(
                new DatabaseInstanceStatusData()
                    .setPod(pod.getMetadata().getName())
                    .setRole(InstanceRole.POOLER)
                    .setReady(isReady(pod)));
        }

        long readyCount = instances.stream().filter(DatabaseInstanceStatusData::isReady).count();

        return
            new DatabaseStatusData()
                .setName(database.getName())
                .setType(database.getType())
                .setInstances(instances)
                .setPooler(measured ? stats : null)
                .setConnections(measured ? stats.getClientsActive() + stats.getClientsWaiting() : null)
                .setState(
                    readyCount == 0
                        ? ElementState.DOWN
                        : readyCount < Math.max(database.getInstances(),1) ? ElementState.DEGRADED : ElementState.UP);
    }

    private static void
    count(Map<String,ConnectionCountData> counts,MetricSample sample)
    {
        String              user        = sample.getLabel("usename");
        String              application = sample.getLabel("application_name");
        String              state       = sample.getLabel("state");
        ConnectionCountData count       =
            counts.computeIfAbsent(
                user + "|" + application + "|" + state,
                k -> new ConnectionCountData().setUser(user).setApplication(application).setState(state));

        count.setCount(count.getCount() + (int)sample.getValue());
    }

    private static List<String>
    difference(Set<String> left,Set<String> right)
    {
        return left.stream().filter(n -> !right.contains(n)).collect(Collectors.toCollection(TreeSet::new)).stream().toList();
    }

    private static boolean
    isReady(Pod pod)
    {
        return
            pod.getStatus() != null &&
            pod.getStatus().getConditions() != null &&
            pod
                .getStatus()
                .getConditions()
                .stream()
                .anyMatch(c -> "Ready".equals(c.getType()) && "True".equals(c.getStatus()));
    }

    private static String
    label(Pod pod,String key)
    {
        return pod.getMetadata().getLabels() == null ? null : pod.getMetadata().getLabels().get(key);
    }

    private static int
    value(Integer value)
    {
        return value == null ? 0 : value;
    }
}

//////////////////////////////////////////////////////////////////////////////
