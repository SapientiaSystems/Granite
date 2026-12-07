//////////////////////////////////////////////////////////////////////////////
// MergeSessionValuesTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import granite.session.server.platform.MockSessionEventSender;
import granite.session.server.domain.IOktaLoginTransactionRepository;
import granite.session.server.domain.ISessionRepository;
import granite.session.server.domain.Session;
import granite.session.service.requestreply.MergeSessionValuesReply;
import granite.session.service.requestreply.MergeSessionValuesRequest;
import granite.session.service.requestreply.SessionClosedReason;
import granite.user.client.requestreply.IUserCommandServiceClient;
import granite.user.client.requestreply.IUserQueryServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.modelmapper.ModelMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class MergeSessionValuesTest
{
    private static final Duration TTL = Duration.ofMinutes(15);
    private static final Instant  NOW = Instant.parse("2026-10-06T12:00:00Z");

    private ISessionRepository        repository;
    private IUserCommandServiceClient userClient;
    private MockSessionEventSender    sender;

    @BeforeEach
    public void
    setUp()
    {
        repository = Mockito.mock(ISessionRepository.class);
        userClient = Mockito.mock(IUserCommandServiceClient.class);
        sender     = new MockSessionEventSender();
        Mockito.when(repository.save(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    public void
    mergeKeepsOtherValuesAndSavesWithoutEvent()
    {
        Map<String,Object> existing = new LinkedHashMap<>();

        existing.put("keep","yes");
        existing.put("granite.subView.home","system");

        Session current = open(901L).setValues(existing);

        Mockito.when(repository.findById(901L)).thenReturn(Optional.of(current));

        MergeSessionValuesReply reply = merge(901L,Map.of("granite.subView.home","metrics","granite.subView.help","chat"));

        assertTrue(reply.isSuccess(),reply.getFailureMessage());
        assertEquals("yes",current.getValues().get("keep"));
        assertEquals("metrics",current.getValues().get("granite.subView.home"));
        assertEquals("chat",current.getValues().get("granite.subView.help"));
        Mockito.verify(repository).save(current);
        assertTrue(sender.getEvents().isEmpty());
    }

    @Test
    public void
    closedSessionRefused()
    {
        Session closed = open(901L).close(SessionClosedReason.LOGOUT,NOW.minusSeconds(30));

        Mockito.when(repository.findById(901L)).thenReturn(Optional.of(closed));

        assertRefused(merge(901L,Map.of("granite.subView.home","metrics")));
    }

    @Test
    public void
    expiredSessionRefused()
    {
        Mockito.when(repository.findById(901L)).thenReturn(Optional.of(open(901L).setExpires(NOW.minusSeconds(1))));

        assertRefused(merge(901L,Map.of("granite.subView.home","metrics")));
    }

    @Test
    public void
    unknownSessionRefused()
    {
        Mockito.when(repository.findById(901L)).thenReturn(Optional.empty());

        assertRefused(merge(901L,Map.of("granite.subView.home","metrics")));
    }

    @Test
    public void
    missingValuesGiveGenericFailure()
    {
        MergeSessionValuesReply reply = merge(901L,null);

        assertFalse(reply.isSuccess());
        assertEquals("Unable to save session values",reply.getFailureMessage());
        Mockito.verify(repository,Mockito.never()).findById(Mockito.any());
    }

    private void
    assertRefused(MergeSessionValuesReply reply)
    {
        assertFalse(reply.isSuccess());
        assertEquals("invalid session",reply.getFailureMessage());
        Mockito.verify(repository,Mockito.never()).save(Mockito.any());
    }

    private Session
    open(Long sessionId)
    {
        return
            new Session()
                .setSessionId(sessionId)
                .setUserId(1L)
                .setDeviceId("device-A")
                .setExpires(NOW.plus(TTL))
                .setAccessToken("token." + sessionId);
    }

    private SessionCommandService
    subject()
    {
        return
            new SessionCommandService(
                repository,
                Mockito.mock(IOktaLoginTransactionRepository.class),
                Mockito.mock(IJwtTokenService.class),
                new RefreshTokenService(),
                userClient,
                Mockito.mock(IUserQueryServiceClient.class),
                Mockito.mock(IOktaClient.class),
                new OktaSettings(),
                new PasswordLoginSettings().setEnabled(true),
                new ApplicationLoginGate(List.of(Session.DEFAULT_APPLICATION),new RequiredAuthoritiesLoginGate(List.of()),Map.of()),
                sender,
                new ModelMapper().registerModule(new MappingModule()),
                Duration.ofHours(24),
                Duration.ofMinutes(2),
                Clock.fixed(NOW,ZoneOffset.UTC),
                new GraniteApplicationRolesManagerSupplier().get(),
                null);
    }

    private MergeSessionValuesReply
    merge(Long sessionId,Map<String,Object> values)
    {
        return
            subject()
                .mergeSessionValues(
                    new MergeSessionValuesRequest()
                        .setSessionId(sessionId)
                        .setValues(values))
                .toCompletableFuture()
                .join();
    }
}

//////////////////////////////////////////////////////////////////////////////
