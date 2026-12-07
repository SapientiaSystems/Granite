//////////////////////////////////////////////////////////////////////////////
// OutboxEventSystemDescriptorEventSender.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.outbox.core.sender.OutboxEventServiceEventSender;

public
class OutboxEventSystemDescriptorEventSender
    extends OutboxEventServiceEventSender<SystemDescriptorEvent,ISystemDescriptorEventSender>
    implements ISystemDescriptorEventSender
{
    public
    OutboxEventSystemDescriptorEventSender(IOutboxEventRepository repository)
    {
        super(new SystemDescriptorEventToOutboxEventMapper(),repository);
    }

    @Override
    protected ISystemDescriptorEventSender
    getSelf()
    {
        return this;
    }
}

//////////////////////////////////////////////////////////////////////////////
