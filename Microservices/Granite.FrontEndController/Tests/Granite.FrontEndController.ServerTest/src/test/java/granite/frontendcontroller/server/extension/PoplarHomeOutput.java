//////////////////////////////////////////////////////////////////////////////
// PoplarHomeOutput.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.extension;

import granite.frontendcontroller.service.requestreply.HomeOutput;

public
class PoplarHomeOutput
    extends HomeOutput
{
    private String greeting;

    public
    PoplarHomeOutput()
    {
        super();
        greeting = null;
    }

    public PoplarHomeOutput
    setGreeting(String g)
    {
        greeting = g;
        return this;
    }

    public String
    getGreeting() { return greeting; }
}

//////////////////////////////////////////////////////////////////////////////
