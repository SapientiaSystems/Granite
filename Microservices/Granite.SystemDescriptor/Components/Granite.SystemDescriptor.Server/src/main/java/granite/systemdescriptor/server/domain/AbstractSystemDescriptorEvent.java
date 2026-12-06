//////////////////////////////////////////////////////////////////////////////
// AbstractSystemDescriptorEvent.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import strata.server.core.domainevent.AbstractDomainEvent;

public abstract
class AbstractSystemDescriptorEvent
    extends AbstractDomainEvent<SystemDescriptor>
    implements ISystemDescriptorEvent
{
    protected
    AbstractSystemDescriptorEvent(String nm,SystemDescriptor src)
    {
        super(nm,src);
    }

    protected
    AbstractSystemDescriptorEvent(String nm,String correlId,SystemDescriptor src)
    {
        super(nm,correlId,src);
    }
}

//////////////////////////////////////////////////////////////////////////////
