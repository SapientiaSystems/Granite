//////////////////////////////////////////////////////////////////////////////
// KubernetesSystemDiscoverer.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.application.ISystemDiscoverer;
import granite.systemdescriptor.server.domain.SystemDescriptor;

public
class KubernetesSystemDiscoverer
    implements ISystemDiscoverer
{
    private final IKubernetesInventoryReader reader;
    private final SystemDescriptorAssembler  assembler;

    public
    KubernetesSystemDiscoverer(IKubernetesInventoryReader r,SystemDescriptorAssembler a)
    {
        reader    = r;
        assembler = a;
    }

    @Override
    public String
    getSystemKey()
    {
        return reader.getNamespace();
    }

    @Override
    public SystemDescriptor
    discover()
    {
        return assembler.assemble(reader.read());
    }
}

//////////////////////////////////////////////////////////////////////////////
