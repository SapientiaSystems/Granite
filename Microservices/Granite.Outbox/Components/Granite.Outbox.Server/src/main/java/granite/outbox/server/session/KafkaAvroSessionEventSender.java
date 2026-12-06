//////////////////////////////////////////////////////////////////////////////
// KafkaAvroSessionEventSender.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.session;

import granite.session.service.event.ISessionEventSender;
import granite.session.service.event.SessionEvent;
import strata.foundation.kafka.event.AbstractKafkaAvroEventSender;
import strata.foundation.kafka.event.IKafkaConfigurationProvider;

public
class KafkaAvroSessionEventSender
    extends AbstractKafkaAvroEventSender<SessionEvent>
    implements ISessionEventSender
{
    public
    KafkaAvroSessionEventSender(IKafkaConfigurationProvider provider,String topic)
    {
        super(
            provider.get(),
            e -> e.getSourceId().toString(),
            SessionEvent.class,
            topic);
    }

}

//////////////////////////////////////////////////////////////////////////////
