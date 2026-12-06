//////////////////////////////////////////////////////////////////////////////
// SystemStatusAssemblerTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.requestreply.DatabaseInstanceStatusData;
import granite.systemdescriptor.service.requestreply.DatabaseStatusData;
import granite.systemdescriptor.service.requestreply.ElementState;
import granite.systemdescriptor.service.requestreply.InstanceRole;
import granite.systemdescriptor.service.requestreply.SystemStatusData;
import granite.systemdescriptor.service.requestreply.WorkloadStatusData;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class SystemStatusAssemblerTest
{
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"),ZoneOffset.UTC);

    private static final String PRIMARY_METRICS =
        "# HELP cnpg_backends_total Number of backends\n" +
        "cnpg_backends_total{application_name=\"PostgreSQL JDBC Driver\",datname=\"granite-db-local\",state=\"idle\",usename=\"test-user\"} 7\n" +
        "cnpg_backends_total{application_name=\"granite-db-2\",datname=\"\",state=\"active\",usename=\"streaming_replica\"} 1\n" +
        "cnpg_pg_replication_lag 0\n" +
        "cnpg_pg_settings_setting{name=\"max_connections\"} 300\n";
    private static final String REPLICA_METRICS =
        "cnpg_backends_total{application_name=\"PostgreSQL JDBC Driver\",datname=\"granite-db-local\",state=\"idle\",usename=\"test-user\"} 2\n" +
        "cnpg_pg_replication_lag 0.025\n";
    private static final String POOLER_METRICS =
        "cnpg_pgbouncer_pools_cl_active{database=\"granite-db-local\",user=\"test-user\"} 5\n" +
        "cnpg_pgbouncer_pools_cl_active{database=\"pgbouncer\",user=\"pgbouncer\"} 1\n" +
        "cnpg_pgbouncer_pools_cl_waiting{database=\"granite-db-local\",user=\"test-user\"} 1\n" +
        "cnpg_pgbouncer_pools_sv_active{database=\"granite-db-local\",user=\"test-user\"} 2\n" +
        "cnpg_pgbouncer_pools_sv_idle{database=\"granite-db-local\",user=\"test-user\"} 3\n";

    @Test
    public void
    workloadWithAnUnreadyPodIsDegraded()
    {
        WorkloadStatusData identity = workload(check(),"granite-identity-commandhost");

        assertEquals(ElementState.DEGRADED,identity.getState());
        assertEquals(2,identity.getDesired());
        assertEquals(1,identity.getReady());
        assertEquals(2,identity.getPods().size());
        assertEquals(ElementState.DOWN,identity.getPods().get(1).getReadiness());
        assertEquals(3,identity.getPods().get(1).getRestarts());
        assertEquals("docker-desktop",identity.getPods().get(0).getNode());
    }

    @Test
    public void
    workloadWithEveryPodReadyIsUp()
    {
        assertEquals(ElementState.UP,workload(check(),"granite-help-queryhost").getState());
        assertEquals(ElementState.UP,check().getFrontends().get(0).getState());
    }

    @Test
    public void
    clusterReportsRolesLagAndConnections()
    {
        DatabaseStatusData cluster = database(check(),"granite-db");

        assertEquals(ElementState.DEGRADED,cluster.getState());
        assertEquals(300,cluster.getMaxConnections());
        assertEquals(10,cluster.getConnections());
        assertEquals("test-user",cluster.getConnectionCounts().get(0).getUser());
        assertEquals(9,cluster.getConnectionCounts().get(0).getCount());

        DatabaseInstanceStatusData primary = cluster.getInstances().get(0);
        DatabaseInstanceStatusData replica = cluster.getInstances().get(1);

        assertEquals(InstanceRole.PRIMARY,primary.getRole());
        assertNull(primary.getLagMs());
        assertEquals(InstanceRole.REPLICA,replica.getRole());
        assertEquals(25L,replica.getLagMs());
        assertFalse(cluster.getInstances().get(2).isReady());
    }

    @Test
    public void
    poolerCountsOnlyItsDatabase()
    {
        DatabaseStatusData pooler = database(check(),"granite-db-rw-local");

        assertEquals(5,pooler.getPooler().getClientsActive());
        assertEquals(1,pooler.getPooler().getClientsWaiting());
        assertEquals(2,pooler.getPooler().getServersActive());
        assertEquals(3,pooler.getPooler().getServersIdle());
        assertEquals(6,pooler.getConnections());
        assertEquals(ElementState.DEGRADED,pooler.getState());
    }

    @Test
    public void
    missingMetricsLeaveCountsUnknown()
    {
        SystemDescriptor snapshot = snapshot();
        SystemStatusData status   =
            new SystemStatusAssembler(CLOCK).assemble(snapshot,KubernetesFixtures.inventory(),snapshot,Map.of(),d -> null);

        assertNull(database(status,"granite-db").getConnections());
        assertNull(database(status,"granite-db-rw-local").getPooler());
    }

    @Test
    public void
    systemIsDegradedAndReportsDrift()
    {
        SystemDescriptor snapshot = snapshot();
        SystemDescriptor live     = snapshot();

        live.setServices(
            live
                .getServices()
                .stream()
                .filter(s -> !s.getName().equals("granite-help-queryhost"))
                .collect(Collectors.toSet()));
        snapshot.setFrontends(Set.of());

        SystemStatusData status =
            new SystemStatusAssembler(CLOCK).assemble(snapshot,KubernetesFixtures.inventory(),live,metrics(),d -> null);

        assertEquals(ElementState.DEGRADED,status.getState());
        assertTrue(status.isKubernetesAvailable());
        assertEquals(List.of("granite-web-apphost"),status.getAppeared());
        assertEquals(List.of("granite-help-queryhost"),status.getDisappeared());
    }

    @Test
    public void
    withoutKubernetesOnlyExternalDatabasesAreChecked()
    {
        SystemDescriptor snapshot =
            new SystemDescriptorAssembler(new SystemDescriptorSettings().setWriterDatabase("db.example/granite-db-prod"),CLOCK)
                .assemble(new KubernetesInventory().setNamespace("granite-prod"));
        SystemStatusData status   =
            new SystemStatusAssembler(CLOCK)
                .assemble(
                    snapshot,
                    new KubernetesInventory(),
                    snapshot,
                    Map.of(),
                    d -> new DatabaseStatusData().setName(d.getName()).setType(d.getType()).setState(ElementState.UP));

        assertFalse(status.isKubernetesAvailable());
        assertTrue(status.getServices().isEmpty());
        assertEquals(ElementState.UP,status.getDatabases().get(0).getState());
        assertEquals(ElementState.UP,status.getState());
    }

    @Test
    public void
    rollUpOfNothingIsUnknown()
    {
        assertEquals(ElementState.UNKNOWN,SystemStatusAssembler.rollUp(List.of(),List.of(),List.of()));
    }

    private static SystemStatusData
    check()
    {
        SystemDescriptor snapshot = snapshot();

        return new SystemStatusAssembler(CLOCK).assemble(snapshot,KubernetesFixtures.inventory(),snapshot,metrics(),d -> null);
    }

    private static SystemDescriptor
    snapshot()
    {
        return new SystemDescriptorAssembler(new SystemDescriptorSettings(),CLOCK).assemble(KubernetesFixtures.inventory());
    }

    private static Map<String,Optional<List<MetricSample>>>
    metrics()
    {
        return
            Map.of(
                "granite-db-1",Optional.of(MetricSample.parse(PRIMARY_METRICS)),
                "granite-db-2",Optional.of(MetricSample.parse(REPLICA_METRICS)),
                "granite-db-rw-local-a",Optional.of(MetricSample.parse(POOLER_METRICS)));
    }

    private static WorkloadStatusData
    workload(SystemStatusData status,String name)
    {
        return status.getServices().stream().filter(s -> s.getName().equals(name)).findFirst().orElseThrow();
    }

    private static DatabaseStatusData
    database(SystemStatusData status,String name)
    {
        return status.getDatabases().stream().filter(d -> d.getName().equals(name)).findFirst().orElseThrow();
    }
}

//////////////////////////////////////////////////////////////////////////////
