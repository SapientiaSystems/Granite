//////////////////////////////////////////////////////////////////////////////
// HomeClientMetrics.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public
class HomeClientMetrics
    implements Serializable
{
    private long                total;
    private long                enabled;
    private long                expiringSoon;
    private long                recentlyUsed;
    private List<HomeCountData> byStatus;

    public
    HomeClientMetrics()
    {
        total        = 0;
        enabled      = 0;
        expiringSoon = 0;
        recentlyUsed = 0;
        byStatus     = new ArrayList<>();
    }

    public HomeClientMetrics
    setTotal(long value)
    {
        total = value;
        return this;
    }

    public HomeClientMetrics
    setEnabled(long value)
    {
        enabled = value;
        return this;
    }

    public HomeClientMetrics
    setExpiringSoon(long value)
    {
        expiringSoon = value;
        return this;
    }

    public HomeClientMetrics
    setRecentlyUsed(long value)
    {
        recentlyUsed = value;
        return this;
    }

    public HomeClientMetrics
    setByStatus(List<HomeCountData> value)
    {
        byStatus = value;
        return this;
    }

    public long
    getTotal() { return total; }

    public long
    getEnabled() { return enabled; }

    public long
    getExpiringSoon() { return expiringSoon; }

    public long
    getRecentlyUsed() { return recentlyUsed; }

    public List<HomeCountData>
    getByStatus() { return byStatus; }
}

//////////////////////////////////////////////////////////////////////////////
