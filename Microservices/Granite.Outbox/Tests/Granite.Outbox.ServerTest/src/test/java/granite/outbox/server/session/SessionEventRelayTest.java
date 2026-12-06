//////////////////////////////////////////////////////////////////////////////
// SessionEventRelayTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.session;

import granite.session.service.event.SessionEvent;
import granite.session.service.event.ISessionEventSender;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import strata.foundation.core.event.EventIdentifiersData;
import strata.foundation.core.event.CompletableSendResult;
import strata.foundation.core.event.SendResult;
import strata.foundation.core.event.StandardEventType;
import strata.outbox.core.repository.OutboxEvent;
import strata.outbox.core.shared.ObjectMapperProvider;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("CommitStage")
public
class SessionEventRelayTest
{
    @Test
    public void
    sessionEventIsRelayedToSessionTopic() throws Exception
    {
        ISessionEventSender sender = mock(ISessionEventSender.class);
        SessionEvent expected =
            SessionEvent
                .newBuilder()
                .setIdentifiers(
                    EventIdentifiersData
                        .newBuilder()
                        .setEventId("test-event-id")
                        .setCorrelationId("test-correlation-id")
                        .setTimestamp(Instant.now())
                        .build())
                .setEventType(StandardEventType.UPDATED)
                .setSourceType("granite.session.server.domain.Session")
                .setSourceId(42L)
                .setClosedReason("LOGOUT")
                .build();

        when(sender.send(any()))
            .thenReturn(
                new CompletableSendResult<>(
                    CompletableFuture.completedFuture(new SendResult<>(expected))));

        SessionEventOutboxEventReceiver receiver =
            new SessionEventOutboxEventReceiver(sender);

        receiver.receive(
            new OutboxEvent()
                .setSourceType(SessionEvent.class.getTypeName())
                .setSourceId("42")
                .setEventType(SessionEvent.class.getSimpleName())
                .setEventPayload(
                    new ObjectMapperProvider()
                        .get()
                        .writeValueAsString(expected)));

        ArgumentCaptor<SessionEvent> captor =
            ArgumentCaptor.forClass(SessionEvent.class);

        verify(sender).send(captor.capture());
        assertEquals(expected.getSourceId(),captor.getValue().getSourceId());
        assertEquals(
            expected.getIdentifiers().getEventId(),
            captor.getValue().getIdentifiers().getEventId());
        assertEquals(expected.getClosedReason(),captor.getValue().getClosedReason());
    }
}

//////////////////////////////////////////////////////////////////////////////
