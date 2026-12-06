//////////////////////////////////////////////////////////////////////////////
// ConnectionCountData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;

public
class ConnectionCountData
    implements Serializable
{
    private String user;
    private String application;
    private String state;
    private int    count;

    public
    ConnectionCountData()
    {
        user        = null;
        application = null;
        state       = null;
        count       = 0;
    }

    public ConnectionCountData
    setUser(String value)
    {
        user = value;
        return this;
    }

    public ConnectionCountData
    setApplication(String value)
    {
        application = value;
        return this;
    }

    public ConnectionCountData
    setState(String value)
    {
        state = value;
        return this;
    }

    public ConnectionCountData
    setCount(int value)
    {
        count = value;
        return this;
    }

    public String
    getUser() { return user; }

    public String
    getApplication() { return application; }

    public String
    getState() { return state; }

    public int
    getCount() { return count; }
}

//////////////////////////////////////////////////////////////////////////////
