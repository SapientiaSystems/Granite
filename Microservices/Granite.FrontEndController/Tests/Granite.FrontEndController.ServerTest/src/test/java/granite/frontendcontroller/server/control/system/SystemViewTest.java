//////////////////////////////////////////////////////////////////////////////
// SystemViewTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.system;

import granite.frontendcontroller.server.application.GraniteHelpServiceClients;
import granite.frontendcontroller.server.control.session.SessionTestSupport;
import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.GetSystemOutputRequest;
import granite.frontendcontroller.service.requestreply.SystemInput;
import granite.frontendcontroller.service.requestreply.SystemOutput;
import granite.systemdescriptor.client.requestreply.ISystemDescriptorCommandServiceClient;
import granite.systemdescriptor.client.requestreply.ISystemDescriptorQueryServiceClient;
import granite.systemdescriptor.service.requestreply.CheckSystemStatusReply;
import granite.systemdescriptor.service.requestreply.CheckSystemStatusRequest;
import granite.systemdescriptor.service.requestreply.DiscoverSystemDescriptorReply;
import granite.systemdescriptor.service.requestreply.DiscoverSystemDescriptorRequest;
import granite.systemdescriptor.service.requestreply.ElementState;
import granite.systemdescriptor.service.requestreply.GetPodLogReply;
import granite.systemdescriptor.service.requestreply.GetPodLogRequest;
import granite.systemdescriptor.service.requestreply.PodLogData;
import granite.systemdescriptor.service.requestreply.PodLogLineData;
import granite.systemdescriptor.service.requestreply.SystemDescriptorData;
import granite.systemdescriptor.service.requestreply.SystemStatusData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class SystemViewTest
{
    private static final Instant NOW = Instant.parse("2026-12-06T18:00:00Z");

    private ISystemDescriptorQueryServiceClient   queryClient;
    private ISystemDescriptorCommandServiceClient commandClient;
    private SystemLoader                          loader;
    private GraniteHelpServiceClients             clients;

    @BeforeEach
    public void
    setUp()
    {
        queryClient   = Mockito.mock(ISystemDescriptorQueryServiceClient.class);
        commandClient = Mockito.mock(ISystemDescriptorCommandServiceClient.class);
        clients       =
            new GraniteHelpServiceClients()
                .setSystemDescriptorQueryClient(() -> queryClient)
                .setSystemDescriptorCommandClient(() -> commandClient);
        loader        = new SystemLoader(clients,Clock.fixed(NOW,ZoneOffset.UTC));

        Mockito
            .when(queryClient.checkSystemStatus(Mockito.any(CheckSystemStatusRequest.class)))
            .thenReturn(
                CompletableFuture.completedFuture(
                    new CheckSystemStatusReply()
                        .setSuccess(true)
                        .setDescriptor(new SystemDescriptorData().setSystemKey("granite-local"))
                        .setStatus(new SystemStatusData().setState(ElementState.UP))));
        Mockito
            .when(commandClient.discoverSystemDescriptor(Mockito.any(DiscoverSystemDescriptorRequest.class)))
            .thenReturn(CompletableFuture.completedFuture(new DiscoverSystemDescriptorReply().setSuccess(true).setChanged(true)));
    }

    @Test
    public void
    anySignedInCallerSeesTheSystem()
        throws Exception
    {
        SystemOutput output = initialize(context(Set.of("ROLE_USER")));

        assertEquals("granite-local",output.getDescriptor().getSystemKey());
        assertEquals(ElementState.UP,output.getStatus().getState());
        assertFalse(output.isCanRediscover());
        assertEquals(NOW.toString(),output.getGenerated());
        assertEquals("Home.System",output.getSource());
        assertEquals("SystemView",output.getDestination());
        assertTrue(output.getFailureMessages().isEmpty());
    }

    @Test
    public void
    adminsMayRediscover()
        throws Exception
    {
        assertTrue(initialize(context(Set.of("ROLE_ADMIN"))).isCanRediscover());
    }

    @Test
    public void
    aFailedCheckIsReported()
        throws Exception
    {
        Mockito
            .when(queryClient.checkSystemStatus(Mockito.any(CheckSystemStatusRequest.class)))
            .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));

        SystemOutput output = initialize(context(Set.of("ROLE_USER")));

        assertNull(output.getStatus());
        assertTrue(output.getFailureMessages().get(0).startsWith("Unable to check the system: "));
    }

    @Test
    public void
    refusesWithoutAVerifiedCaller()
        throws Exception
    {
        SystemOutput output =
            new InitializeSystemView(loader,SessionTestSupport.context("d",null,null))
                .apply(new GetSystemOutputRequest().setSource("Home.System").setDestination("SystemView"))
                .toCompletableFuture()
                .get();

        assertEquals(List.of(InitializeSystemView.NOT_AUTHENTICATED),output.getFailureMessages());
        Mockito.verifyNoInteractions(queryClient);
    }

    @Test
    public void
    rediscoverRunsDiscoveryThenReloads()
        throws Exception
    {
        SystemOutput output = rediscover(context(Set.of("ROLE_ADMIN")));

        Mockito.verify(commandClient).discoverSystemDescriptor(Mockito.any(DiscoverSystemDescriptorRequest.class));
        assertEquals("granite-local",output.getDescriptor().getSystemKey());
        assertEquals("Rediscover",output.getCommand().orElse(null));
        assertTrue(output.getFailureMessages().isEmpty());
    }

    @Test
    public void
    rediscoverIsRefusedForNonAdmins()
        throws Exception
    {
        SystemOutput output = rediscover(context(Set.of("ROLE_AUDITOR")));

        Mockito.verifyNoInteractions(commandClient);
        assertEquals(List.of(RediscoverSystemView.NOT_AUTHORIZED),output.getFailureMessages());
        assertEquals(ElementState.UP,output.getStatus().getState());
    }

    @Test
    public void
    aFailedRediscoveryIsReportedWithTheStatus()
        throws Exception
    {
        Mockito
            .when(commandClient.discoverSystemDescriptor(Mockito.any(DiscoverSystemDescriptorRequest.class)))
            .thenReturn(CompletableFuture.completedFuture(new DiscoverSystemDescriptorReply().setSuccess(false).setFailureMessage("no api")));

        SystemOutput output = rediscover(context(Set.of("ROLE_ADMIN")));

        assertEquals(List.of("Unable to rediscover the system: no api"),output.getFailureMessages());
        assertEquals(ElementState.UP,output.getStatus().getState());
    }

    @Test
    public void
    adminsTailAPodLog()
        throws Exception
    {
        ArgumentCaptor<GetPodLogRequest> request = ArgumentCaptor.forClass(GetPodLogRequest.class);

        Mockito
            .when(queryClient.getPodLog(Mockito.any(GetPodLogRequest.class)))
            .thenReturn(
                CompletableFuture.completedFuture(
                    new GetPodLogReply()
                        .setSuccess(true)
                        .setLog(
                            new PodLogData()
                                .setPod("granite-db-1")
                                .setContainer("postgres")
                                .setLines(List.of(new PodLogLineData().setTimestamp("2026-12-06T18:00:01Z").setText("checkpoint")))
                                .setLastTimestamp("2026-12-06T18:00:01Z"))));

        SystemOutput output = tail(context(Set.of("ROLE_ADMIN")),"granite-db-1");

        Mockito.verify(queryClient).getPodLog(request.capture());
        Mockito.verify(queryClient,Mockito.never()).checkSystemStatus(Mockito.any());
        assertEquals("granite-db-1",request.getValue().getPod());
        assertEquals("postgres",request.getValue().getContainer());
        assertTrue(request.getValue().isPrevious());
        assertEquals("2026-12-06T18:00:00Z",request.getValue().getSinceTime());
        assertEquals(300,request.getValue().getTailLines());
        assertEquals("checkpoint",output.getPodLog().getLines().get(0).getText());
        assertTrue(output.isCanTailPodLogs());
        assertEquals("PodLogView",output.getDestination());
        assertTrue(output.getFailureMessages().isEmpty());
    }

    @Test
    public void
    tailingIsRefusedForNonAdmins()
        throws Exception
    {
        SystemOutput output = tail(context(Set.of("ROLE_AUDITOR")),"granite-db-1");

        Mockito.verifyNoInteractions(queryClient);
        assertEquals(List.of(TailPodLog.NOT_AUTHORIZED),output.getFailureMessages());
        assertFalse(output.isCanTailPodLogs());
        assertFalse(initialize(context(Set.of("ROLE_AUDITOR"))).isCanTailPodLogs());
    }

    @Test
    public void
    aFailedTailIsReported()
        throws Exception
    {
        Mockito
            .when(queryClient.getPodLog(Mockito.any(GetPodLogRequest.class)))
            .thenReturn(CompletableFuture.completedFuture(new GetPodLogReply().setSuccess(false).setFailureMessage("Unable to read the pod log: gone")));

        assertEquals(
            List.of("Unable to tail the pod log: Unable to read the pod log: gone"),
            tail(context(Set.of("ROLE_ADMIN")),"granite-db-1").getFailureMessages());
        assertEquals(List.of(TailPodLog.NO_POD),tail(context(Set.of("ROLE_ADMIN")),"").getFailureMessages());
    }

    private SystemOutput
    tail(SessionRequestContext context,String pod)
        throws Exception
    {
        return
            new TailPodLog(clients,loader,context,Clock.fixed(NOW,ZoneOffset.UTC))
                .apply(
                    new SystemInput()
                        .setPod(pod)
                        .setContainer("postgres")
                        .setPrevious(true)
                        .setSinceTime("2026-12-06T18:00:00Z")
                        .setTailLines(300)
                        .setSource("Home.System")
                        .setCommand("TailPodLog")
                        .setDestination("PodLogView"))
                .toCompletableFuture()
                .get();
    }

    private SessionRequestContext
    context(Set<String> authorities)
    {
        Jwt jwt =
            Jwt.withTokenValue("verified.token.value")
                .header("alg","RS256")
                .jti("11")
                .subject("7")
                .claim("authorities",List.copyOf(authorities))
                .build();

        return new SessionRequestContext(Map.of(),jwt);
    }

    private SystemOutput
    initialize(SessionRequestContext context)
        throws Exception
    {
        return
            new InitializeSystemView(loader,context)
                .apply(new GetSystemOutputRequest().setSource("Home.System").setDestination("SystemView"))
                .toCompletableFuture()
                .get();
    }

    private SystemOutput
    rediscover(SessionRequestContext context)
        throws Exception
    {
        return
            new RediscoverSystemView(clients,loader,context)
                .apply(new SystemInput().setSource("Home.System").setCommand("Rediscover").setDestination("SystemView"))
                .toCompletableFuture()
                .get();
    }
}

//////////////////////////////////////////////////////////////////////////////
