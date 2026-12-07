//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorKafkaEventReceiver.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.client.event;

import granite.systemdescriptor.service.event.ISystemDescriptorEventListener;
import granite.systemdescriptor.service.event.ISystemDescriptorEventReceiver;
import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import strata.foundation.kafka.event.AbstractKafkaEventReceiver;

import java.util.Map;

public
class SystemDescriptorKafkaEventReceiver
    extends AbstractKafkaEventReceiver<SystemDescriptorEvent,ISystemDescriptorEventListener>
    implements ISystemDescriptorEventReceiver
{
    public
    SystemDescriptorKafkaEventReceiver(Map<String,Object> p,String topic)
    {
        super(p,SystemDescriptorEvent.class,topic);
    }
}

//////////////////////////////////////////////////////////////////////////////
