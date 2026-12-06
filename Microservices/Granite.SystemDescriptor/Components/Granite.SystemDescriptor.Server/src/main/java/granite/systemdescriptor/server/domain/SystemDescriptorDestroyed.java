//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorDestroyed.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

public
class SystemDescriptorDestroyed
    extends AbstractSystemDescriptorEvent
{
    public
    SystemDescriptorDestroyed(SystemDescriptor src)
    {
        super("SystemDescriptorDestroyed",src);
    }

    public
    SystemDescriptorDestroyed(String correlId,SystemDescriptor src)
    {
        super("SystemDescriptorDestroyed",correlId,src);
    }
}

//////////////////////////////////////////////////////////////////////////////
