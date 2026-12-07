//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorAssemblerTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.domain.DatabaseDescriptor;
import granite.systemdescriptor.server.domain.FrontEndDescriptor;
import granite.systemdescriptor.server.domain.ServiceDescriptor;
import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.requestreply.DatabaseAccess;
import granite.systemdescriptor.service.requestreply.DatabaseType;
import granite.systemdescriptor.service.requestreply.ServiceRole;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class SystemDescriptorAssemblerTest
{
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"),ZoneOffset.UTC);

    @Test
    public void
    groupedHostListsTheServicesItHosts()
    {
        ServiceDescriptor identity = service(assemble(),"granite-identity-commandhost");

        assertEquals("Identity Command",identity.getDisplayName());
        assertEquals(ServiceRole.COMMAND,identity.getRole());
        assertEquals(Set.of("user","session","client"),identity.getHostedServices());
        assertTrue(identity.isGrouped());
        assertEquals(1,identity.getMinReplicas());
        assertEquals(2,identity.getMaxReplicas());
        assertEquals("/health/readiness",identity.getHealthPath());
        assertEquals(8103,identity.getPort());
        assertEquals("https",identity.getScheme());
    }

    @Test
    public void
    systemServiceHostServesCommandAndQuery()
    {
        KubernetesInventory inventory   = KubernetesFixtures.inventory();
        List<Deployment>    deployments = new ArrayList<>(inventory.getDeployments());
        List<Service>       services    = new ArrayList<>(inventory.getServices());

        deployments.add(KubernetesFixtures.deployment("granite-system-servicehost","system","service",8107,1,1));
        services.add(KubernetesFixtures.service("granite-systemdescriptor-commandhost","granite-system-servicehost"));
        services.add(KubernetesFixtures.service("granite-systemdescriptor-queryhost","granite-system-servicehost"));

        ServiceDescriptor system =
            service(
                new SystemDescriptorAssembler(new SystemDescriptorSettings().setEnvironment("local"),CLOCK)
                    .assemble(inventory.setDeployments(deployments).setServices(services)),
                "granite-system-servicehost");

        assertEquals(ServiceRole.SERVICE,system.getRole());
        assertEquals(Set.of("systemdescriptor"),system.getHostedServices());
        assertEquals(8107,system.getPort());
    }

    @Test
    public void
    singleServiceIsNotGrouped()
    {
        ServiceDescriptor gateway = service(assemble(),"granite-gateway-servicehost");

        assertEquals(ServiceRole.GATEWAY,gateway.getRole());
        assertTrue(gateway.getHostedServices().isEmpty());
        assertFalse(gateway.isGrouped());
    }

    @Test
    public void
    webDeploymentsAreFrontEndsWithTheirIngressHosts()
    {
        SystemDescriptor   descriptor = assemble();
        FrontEndDescriptor web        = descriptor.getFrontends().iterator().next();

        assertEquals(1,descriptor.getFrontends().size());
        assertEquals("granite-web-apphost",web.getName());
        assertEquals("Web App",web.getDisplayName());
        assertEquals(Set.of("granite.localhost"),web.getHosts());
        assertEquals("granite",web.getApplication());
    }

    @Test
    public void
    deploymentsWithoutAMicroserviceLabelAreIgnored()
    {
        assertTrue(assemble().getServices().stream().noneMatch(s -> s.getName().equals("granite-oauth2-mock")));
    }

    @Test
    public void
    cloudNativePgClusterAndPoolerAreDatabases()
    {
        SystemDescriptor   descriptor = assemble();
        DatabaseDescriptor cluster    = database(descriptor,"granite-db");
        DatabaseDescriptor pooler     = database(descriptor,"granite-db-rw-local");

        assertEquals(DatabaseType.CNPG_CLUSTER,cluster.getType());
        assertEquals("granite-db-rw:5432",cluster.getEndpoint());
        assertEquals("granite-db-local",cluster.getDatabase());
        assertEquals(3,cluster.getInstances());
        assertEquals(250,cluster.getMaxConnections());
        assertEquals(DatabaseType.POOLER,pooler.getType());
        assertEquals(DatabaseAccess.READ_WRITE,pooler.getAccess());
        assertEquals("granite-db",pooler.getCluster());
        assertEquals("granite-db-local",pooler.getDatabase());
        assertEquals(2,pooler.getInstances());
    }

    @Test
    public void
    externalDatabasesAreDescribedWhenNoClusterExists()
    {
        SystemDescriptorSettings settings =
            new SystemDescriptorSettings()
                .setEnvironment("production")
                .setWriterDatabase("writer.example:5432/granite-db-prod")
                .setReaderDatabase("reader.example/granite-db-prod");
        SystemDescriptor         descriptor =
            new SystemDescriptorAssembler(settings,CLOCK).assemble(new KubernetesInventory().setNamespace("granite-prod"));

        assertFalse(descriptor.isKubernetes());
        assertEquals(DatabaseType.EXTERNAL,database(descriptor,"writer").getType());
        assertEquals("writer.example:5432",database(descriptor,"writer").getEndpoint());
        assertEquals(DatabaseAccess.READ_ONLY,database(descriptor,"reader").getAccess());
        assertEquals("reader.example:5432",database(descriptor,"reader").getEndpoint());
        assertEquals("granite-db-prod",database(descriptor,"reader").getDatabase());
    }

    @Test
    public void
    unavailableKubernetesYieldsAnEmptyDescriptor()
    {
        SystemDescriptor descriptor =
            new SystemDescriptorAssembler(new SystemDescriptorSettings(),CLOCK).assemble(new KubernetesInventory().setNamespace("default"));

        assertFalse(descriptor.isKubernetes());
        assertTrue(descriptor.getServices().isEmpty());
        assertTrue(descriptor.getDatabases().isEmpty());
        assertNull(descriptor.getEnvironment());
    }

    @Test
    public void
    displayNamesDropThePrefixAndHostSuffix()
    {
        assertEquals("FrontEndController User",SystemDescriptorAssembler.displayName("granite-frontendcontroller-userhost"));
        assertEquals("Gateway Service",SystemDescriptorAssembler.displayName("granite-gateway-servicehost"));
    }

    private static SystemDescriptor
    assemble()
    {
        return
            new SystemDescriptorAssembler(new SystemDescriptorSettings().setEnvironment("local"),CLOCK)
                .assemble(KubernetesFixtures.inventory());
    }

    private static ServiceDescriptor
    service(SystemDescriptor descriptor,String name)
    {
        return descriptor.getServices().stream().filter(s -> s.getName().equals(name)).findFirst().orElseThrow();
    }

    private static DatabaseDescriptor
    database(SystemDescriptor descriptor,String name)
    {
        return descriptor.getDatabases().stream().filter(d -> d.getName().equals(name)).findFirst().orElseThrow();
    }
}

//////////////////////////////////////////////////////////////////////////////
