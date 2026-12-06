//////////////////////////////////////////////////////////////////////////////
// ISystemDescriptorEventToOutboxEventMapper.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import strata.outbox.core.sender.ISourceToOutboxEventMapper;

public
interface ISystemDescriptorEventToOutboxEventMapper
    extends ISourceToOutboxEventMapper<SystemDescriptorEvent> {}

//////////////////////////////////////////////////////////////////////////////
