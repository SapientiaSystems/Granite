//////////////////////////////////////////////////////////////////////////////
// SessionEventOutboxEventReceiver.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.session;

import granite.session.service.event.ISessionEventSender;
import granite.session.service.event.SessionEvent;
import strata.outbox.core.receiver.ServiceEventOutboxEventReceiver;
import strata.outbox.core.sender.SendException;

public
class SessionEventOutboxEventReceiver
    extends ServiceEventOutboxEventReceiver<SessionEvent,ISessionEventSender>
{
    public
    SessionEventOutboxEventReceiver(ISessionEventSender sender)
        throws SendException
    {
        super(SessionEvent.class,sender);
    }
}

//////////////////////////////////////////////////////////////////////////////
