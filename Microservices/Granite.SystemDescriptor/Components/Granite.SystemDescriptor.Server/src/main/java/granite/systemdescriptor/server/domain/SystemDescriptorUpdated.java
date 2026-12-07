//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorUpdated.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

public
class SystemDescriptorUpdated
    extends AbstractSystemDescriptorEvent
{
    public
    SystemDescriptorUpdated(SystemDescriptor src)
    {
        super("SystemDescriptorUpdated",src);
    }

    public
    SystemDescriptorUpdated(String correlId,SystemDescriptor src)
    {
        super("SystemDescriptorUpdated",correlId,src);
    }
}

//////////////////////////////////////////////////////////////////////////////
