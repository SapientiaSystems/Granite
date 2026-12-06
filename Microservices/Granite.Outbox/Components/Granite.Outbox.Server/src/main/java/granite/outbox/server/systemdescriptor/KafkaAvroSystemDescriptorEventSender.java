//////////////////////////////////////////////////////////////////////////////
// KafkaAvroSystemDescriptorEventSender.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.systemdescriptor;

import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import strata.foundation.kafka.event.AbstractKafkaAvroEventSender;
import strata.foundation.kafka.event.IKafkaConfigurationProvider;

public
class KafkaAvroSystemDescriptorEventSender
    extends AbstractKafkaAvroEventSender<SystemDescriptorEvent>
    implements ISystemDescriptorEventSender
{
    public
    KafkaAvroSystemDescriptorEventSender(IKafkaConfigurationProvider provider,String topic)
    {
        super(
            provider.get(),
            e -> e.getSourceId().toString(),
            SystemDescriptorEvent.class,
            topic);
    }

}

//////////////////////////////////////////////////////////////////////////////
