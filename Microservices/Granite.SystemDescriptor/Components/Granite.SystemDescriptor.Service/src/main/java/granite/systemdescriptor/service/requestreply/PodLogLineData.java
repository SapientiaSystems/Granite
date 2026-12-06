//////////////////////////////////////////////////////////////////////////////
// PodLogLineData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;

public
class PodLogLineData
    implements Serializable
{
    private String timestamp;
    private String text;

    public
    PodLogLineData()
    {
        timestamp = null;
        text      = null;
    }

    public PodLogLineData
    setTimestamp(String value)
    {
        timestamp = value;
        return this;
    }

    public PodLogLineData
    setText(String value)
    {
        text = value;
        return this;
    }

    public String
    getTimestamp() { return timestamp; }

    public String
    getText() { return text; }
}

//////////////////////////////////////////////////////////////////////////////
