//////////////////////////////////////////////////////////////////////////////
// GetSystemOutputRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import strata.foundation.core.transfer.Cookie;
import strata.frontendcontroller.service.requestreply.GetOutputRequest;

import java.time.Instant;
import java.util.UUID;

public
class GetSystemOutputRequest
    extends GetOutputRequest
{
    public
    GetSystemOutputRequest()
    {
        super();
    }

    @Override
    public GetSystemOutputRequest
    setRequestId(UUID requestId)
    {
        return (GetSystemOutputRequest)super.setRequestId(requestId);
    }

    @Override
    public GetSystemOutputRequest
    setTimestamp(Instant timestamp)
    {
        return (GetSystemOutputRequest)super.setTimestamp(timestamp);
    }

    @Override
    public GetSystemOutputRequest
    addHeader(String name,Object value)
    {
        return (GetSystemOutputRequest)super.addHeader(name,value);
    }

    @Override
    public GetSystemOutputRequest
    clearHeaders()
    {
        return (GetSystemOutputRequest)super.clearHeaders();
    }

    @Override
    public GetSystemOutputRequest
    addCookie(Cookie cookie)
    {
        return (GetSystemOutputRequest)super.addCookie(cookie);
    }

    @Override
    public GetSystemOutputRequest
    clearCookies()
    {
        return (GetSystemOutputRequest)super.clearCookies();
    }

    @Override
    public GetSystemOutputRequest
    setUserId(Long id)
    {
        return (GetSystemOutputRequest)super.setUserId(id);
    }

    @Override
    public GetSystemOutputRequest
    setSource(String s)
    {
        return (GetSystemOutputRequest)super.setSource(s);
    }

    @Override
    public GetSystemOutputRequest
    setCommand(String s)
    {
        return (GetSystemOutputRequest)super.setCommand(s);
    }

    @Override
    public GetSystemOutputRequest
    setDestination(String d)
    {
        return (GetSystemOutputRequest)super.setDestination(d);
    }
}

//////////////////////////////////////////////////////////////////////////////
