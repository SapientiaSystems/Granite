//////////////////////////////////////////////////////////////////////////////
// PodLogData.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.io.Serializable;
import java.util.List;

public
class PodLogData
    implements Serializable
{
    private String               pod;
    private String               container;
    private List<String>         containers;
    private int                  restarts;
    private boolean              previous;
    private List<PodLogLineData> lines;
    private String               lastTimestamp;

    public
    PodLogData()
    {
        pod           = null;
        container     = null;
        containers    = List.of();
        restarts      = 0;
        previous      = false;
        lines         = List.of();
        lastTimestamp = null;
    }

    public PodLogData
    setPod(String value)
    {
        pod = value;
        return this;
    }

    public PodLogData
    setContainer(String value)
    {
        container = value;
        return this;
    }

    public PodLogData
    setContainers(List<String> value)
    {
        containers = value;
        return this;
    }

    public PodLogData
    setRestarts(int value)
    {
        restarts = value;
        return this;
    }

    public PodLogData
    setPrevious(boolean value)
    {
        previous = value;
        return this;
    }

    public PodLogData
    setLines(List<PodLogLineData> value)
    {
        lines = value;
        return this;
    }

    public PodLogData
    setLastTimestamp(String value)
    {
        lastTimestamp = value;
        return this;
    }

    public String
    getPod() { return pod; }

    public String
    getContainer() { return container; }

    public List<String>
    getContainers() { return containers; }

    public int
    getRestarts() { return restarts; }

    public boolean
    isPrevious() { return previous; }

    public List<PodLogLineData>
    getLines() { return lines; }

    public String
    getLastTimestamp() { return lastTimestamp; }
}

//////////////////////////////////////////////////////////////////////////////
