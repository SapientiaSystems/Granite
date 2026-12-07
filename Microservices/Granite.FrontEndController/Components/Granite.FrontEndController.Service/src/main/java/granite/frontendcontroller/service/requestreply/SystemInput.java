//////////////////////////////////////////////////////////////////////////////
// SystemInput.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import strata.frontendcontroller.service.requestreply.FrontEndInput;

public
class SystemInput
    extends FrontEndInput
{
    private String  pod;
    private String  container;
    private boolean previous;
    private String  sinceTime;
    private Integer tailLines;

    public
    SystemInput()
    {
        super();
        pod       = null;
        container = null;
        previous  = false;
        sinceTime = null;
        tailLines = null;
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

    public SystemInput
    setPod(String value)
    {
        pod = value;
        return this;
    }

    public SystemInput
    setContainer(String value)
    {
        container = value;
        return this;
    }

    public SystemInput
    setPrevious(boolean value)
    {
        previous = value;
        return this;
    }

    public SystemInput
    setSinceTime(String value)
    {
        sinceTime = value;
        return this;
    }

    public SystemInput
    setTailLines(Integer value)
    {
        tailLines = value;
        return this;
    }

    public String
    getPod() { return pod; }

    public String
    getContainer() { return container; }

    public boolean
    isPrevious() { return previous; }

    public String
    getSinceTime() { return sinceTime; }

    public Integer
    getTailLines() { return tailLines; }
}

//////////////////////////////////////////////////////////////////////////////
