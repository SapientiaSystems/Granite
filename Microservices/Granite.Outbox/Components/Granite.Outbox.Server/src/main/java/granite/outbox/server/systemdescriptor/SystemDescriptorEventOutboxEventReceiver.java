//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorEventOutboxEventReceiver.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.systemdescriptor;

import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import strata.outbox.core.receiver.ServiceEventOutboxEventReceiver;
import strata.outbox.core.sender.SendException;

public
class SystemDescriptorEventOutboxEventReceiver
    extends ServiceEventOutboxEventReceiver<SystemDescriptorEvent,ISystemDescriptorEventSender>
{
    public
    SystemDescriptorEventOutboxEventReceiver(ISystemDescriptorEventSender sender)
        throws SendException
    {
        super(SystemDescriptorEvent.class,sender);
    }
}

//////////////////////////////////////////////////////////////////////////////
