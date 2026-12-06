//////////////////////////////////////////////////////////////////////////////
// GetPodLogRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceRequest;
import strata.foundation.core.transfer.Cookie;

import java.time.Instant;
import java.util.UUID;

public
class GetPodLogRequest
    extends AbstractServiceRequest
{
    private String  pod;
    private String  container;
    private boolean previous;
    private String  sinceTime;
    private Integer tailLines;

    public
    GetPodLogRequest()
    {
        super();
        pod       = null;
        container = null;
        previous  = false;
        sinceTime = null;
        tailLines = null;
    }

    @Override
    public GetPodLogRequest
    setRequestId(UUID requestId)
    {
        return (GetPodLogRequest)super.setRequestId(requestId);
    }

    @Override
    public GetPodLogRequest
    setTimestamp(Instant timestamp)
    {
        return (GetPodLogRequest)super.setTimestamp(timestamp);
    }

    @Override
    public GetPodLogRequest
    addHeader(String name,Object value)
    {
        return (GetPodLogRequest)super.addHeader(name,value);
    }

    @Override
    public GetPodLogRequest
    clearHeaders()
    {
        return (GetPodLogRequest)super.clearHeaders();
    }

    @Override
    public GetPodLogRequest
    addCookie(Cookie cookie)
    {
        return (GetPodLogRequest)super.addCookie(cookie);
    }

    @Override
    public GetPodLogRequest
    clearCookies()
    {
        return (GetPodLogRequest)super.clearCookies();
    }

    public GetPodLogRequest
    setPod(String value)
    {
        pod = value;
        return this;
    }

    public GetPodLogRequest
    setContainer(String value)
    {
        container = value;
        return this;
    }

    public GetPodLogRequest
    setPrevious(boolean value)
    {
        previous = value;
        return this;
    }

    public GetPodLogRequest
    setSinceTime(String value)
    {
        sinceTime = value;
        return this;
    }

    public GetPodLogRequest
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
