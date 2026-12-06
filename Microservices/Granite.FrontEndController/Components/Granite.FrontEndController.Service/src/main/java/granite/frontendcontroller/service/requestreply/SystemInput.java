//////////////////////////////////////////////////////////////////////////////
// SystemInput.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import strata.frontendcontroller.service.requestreply.FrontEndInput;

public
class SystemInput
    extends FrontEndInput
{
    public
    SystemInput()
    {
        super();
    }

    @Override
    public SystemInput
    setUserId(Long id)
    {
        return (SystemInput)super.setUserId(id);
    }

    @Override
    public SystemInput
    setSource(String src)
    {
        return (SystemInput)super.setSource(src);
    }

    @Override
    public SystemInput
    setDestination(String dest)
    {
        return (SystemInput)super.setDestination(dest);
    }

    @Override
    public SystemInput
    setCommand(String cmd)
    {
        return (SystemInput)super.setCommand(cmd);
    }
}

//////////////////////////////////////////////////////////////////////////////
