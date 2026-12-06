//////////////////////////////////////////////////////////////////////////////
// CheckSystemStatusRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceRequest;
import strata.foundation.core.transfer.Cookie;

import java.time.Instant;
import java.util.UUID;

public
class CheckSystemStatusRequest
    extends AbstractServiceRequest
{
    public
    CheckSystemStatusRequest()
    {
        super();
    }

    @Override
    public CheckSystemStatusRequest
    setRequestId(UUID requestId)
    {
        return (CheckSystemStatusRequest)super.setRequestId(requestId);
    }

    @Override
    public CheckSystemStatusRequest
    setTimestamp(Instant timestamp)
    {
        return (CheckSystemStatusRequest)super.setTimestamp(timestamp);
    }

    @Override
    public CheckSystemStatusRequest
    addHeader(String name,Object value)
    {
        return (CheckSystemStatusRequest)super.addHeader(name,value);
    }

    @Override
    public CheckSystemStatusRequest
    clearHeaders()
    {
        return (CheckSystemStatusRequest)super.clearHeaders();
    }

    @Override
    public CheckSystemStatusRequest
    addCookie(Cookie cookie)
    {
        return (CheckSystemStatusRequest)super.addCookie(cookie);
    }

    @Override
    public CheckSystemStatusRequest
    clearCookies()
    {
        return (CheckSystemStatusRequest)super.clearCookies();
    }
}

//////////////////////////////////////////////////////////////////////////////
