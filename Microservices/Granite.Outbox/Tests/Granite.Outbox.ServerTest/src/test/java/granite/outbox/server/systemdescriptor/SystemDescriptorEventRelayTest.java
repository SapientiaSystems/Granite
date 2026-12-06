//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorEventRelayTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.systemdescriptor;

import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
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
class SystemDescriptorEventRelayTest
{
    @Test
    public void
    clientEventIsRelayedToSystemDescriptorTopic() throws Exception
    {
        ISystemDescriptorEventSender sender = mock(ISystemDescriptorEventSender.class);
        SystemDescriptorEvent expected =
            SystemDescriptorEvent
                .newBuilder()
                .setIdentifiers(
                    EventIdentifiersData
                        .newBuilder()
                        .setEventId("test-event-id")
                        .setCorrelationId("test-correlation-id")
                        .setTimestamp(Instant.now())
                        .build())
                .setEventType(StandardEventType.CREATED)
                .setSourceType("granite.client.server.domain.SystemDescriptor")
                .setSourceId(42L)
                .build();

        when(sender.send(any()))
            .thenReturn(
                new CompletableSendResult<>(
                    CompletableFuture.completedFuture(new SendResult<>(expected))));

        SystemDescriptorEventOutboxEventReceiver receiver =
            new SystemDescriptorEventOutboxEventReceiver(sender);

        receiver.receive(
            new OutboxEvent()
                .setSourceType(SystemDescriptorEvent.class.getTypeName())
                .setSourceId("42")
                .setEventType(SystemDescriptorEvent.class.getSimpleName())
                .setEventPayload(
                    new ObjectMapperProvider()
                        .get()
                        .writeValueAsString(expected)));

        ArgumentCaptor<SystemDescriptorEvent> captor =
            ArgumentCaptor.forClass(SystemDescriptorEvent.class);

        verify(sender).send(captor.capture());
        assertEquals(expected.getSourceId(),captor.getValue().getSourceId());
        assertEquals(
            expected.getIdentifiers().getEventId(),
            captor.getValue().getIdentifiers().getEventId());
    }
}

//////////////////////////////////////////////////////////////////////////////
