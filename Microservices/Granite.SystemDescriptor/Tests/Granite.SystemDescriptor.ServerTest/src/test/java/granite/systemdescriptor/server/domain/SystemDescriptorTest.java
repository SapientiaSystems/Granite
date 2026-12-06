//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import granite.systemdescriptor.service.requestreply.DatabaseAccess;
import granite.systemdescriptor.service.requestreply.DatabaseType;
import granite.systemdescriptor.service.requestreply.ServiceRole;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class SystemDescriptorTest
{
    private static final Instant T1 = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-01T11:00:00Z");

    @Test
    public void
    rediscoverWithSameContentOnlyMovesTheDiscoveredTime()
    {
        SystemDescriptor stored = descriptor(T1,2);

        assertFalse(stored.rediscover(descriptor(T2,2)));
        assertEquals(T2,stored.getDiscovered());
        assertEquals(2,stored.getServices().iterator().next().getMaxReplicas());
    }

    @Test
    public void
    rediscoverWithChangedContentReplacesTheElements()
    {
        SystemDescriptor stored = descriptor(T1,2);

        assertTrue(stored.rediscover(descriptor(T2,4)));
        assertEquals(4,stored.getServices().iterator().next().getMaxReplicas());
    }

    @Test
    public void
    elementNamesCoverEveryKind()
    {
        assertEquals(Set.of("granite-db","granite-help-queryhost","granite-web-apphost"),descriptor(T1,2).getElementNames());
    }

    @Test
    public void
    descriptorSetsSurviveTheJsonColumn()
    {
        ServiceDescriptorSetConverter converter = new ServiceDescriptorSetConverter();
        Set<ServiceDescriptor>        services  = descriptor(T1,2).getServices();

        assertEquals(services,converter.convertToEntityAttribute(converter.convertToDatabaseColumn(services)));
        assertTrue(converter.convertToEntityAttribute(null).isEmpty());
    }

    private static SystemDescriptor
    descriptor(Instant discovered,int maxReplicas)
    {
        return
            new SystemDescriptor()
                .setSystemKey("granite-local")
                .setEnvironment("local")
                .setDiscovered(discovered)
                .setKubernetes(true)
                .setFrontends(
                    Set.of(
                        new FrontEndDescriptor()
                            .setName("granite-web-apphost")
                            .setDeployment("granite-web-apphost")
                            .setMinReplicas(1)
                            .setMaxReplicas(2)
                            .setApplication("granite")
                            .setHosts(Set.of("granite.localhost"))))
                .setServices(
                    Set.of(
                        new ServiceDescriptor()
                            .setName("granite-help-queryhost")
                            .setDeployment("granite-help-queryhost")
                            .setMinReplicas(1)
                            .setMaxReplicas(maxReplicas)
                            .setSelector(Map.of("app","granite-help-queryhost"))
                            .setRole(ServiceRole.QUERY)
                            .setHostedServices(Set.of("content","agent","feedback","survey"))
                            .setGrouped(true)))
                .setDatabases(
                    Set.of(
                        new DatabaseDescriptor()
                            .setName("granite-db")
                            .setType(DatabaseType.CNPG_CLUSTER)
                            .setEndpoint("granite-db-rw:5432")
                            .setAccess(DatabaseAccess.READ_WRITE)
                            .setInstances(3)));
    }
}

//////////////////////////////////////////////////////////////////////////////
