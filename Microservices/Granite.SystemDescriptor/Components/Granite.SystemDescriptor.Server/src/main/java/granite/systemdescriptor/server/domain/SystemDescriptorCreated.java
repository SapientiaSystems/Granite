//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorCreated.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

public
class SystemDescriptorCreated
    extends AbstractSystemDescriptorEvent
{
    public
    SystemDescriptorCreated(SystemDescriptor src)
    {
        super("SystemDescriptorCreated",src);
    }

    public
    SystemDescriptorCreated(String correlId,SystemDescriptor src)
    {
        super("SystemDescriptorCreated",correlId,src);
    }
}

//////////////////////////////////////////////////////////////////////////////
