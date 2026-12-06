//////////////////////////////////////////////////////////////////////////////
// GetSystemDescriptorRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceRequest;
import strata.foundation.core.transfer.Cookie;

import java.time.Instant;
import java.util.UUID;

public
class GetSystemDescriptorRequest
    extends AbstractServiceRequest
{
    public
    GetSystemDescriptorRequest()
    {
        super();
    }

    @Override
    public GetSystemDescriptorRequest
    setRequestId(UUID requestId)
    {
        return (GetSystemDescriptorRequest)super.setRequestId(requestId);
    }

    @Override
    public GetSystemDescriptorRequest
    setTimestamp(Instant timestamp)
    {
        return (GetSystemDescriptorRequest)super.setTimestamp(timestamp);
    }

    @Override
    public GetSystemDescriptorRequest
    addHeader(String name,Object value)
    {
        return (GetSystemDescriptorRequest)super.addHeader(name,value);
    }

    @Override
    public GetSystemDescriptorRequest
    clearHeaders()
    {
        return (GetSystemDescriptorRequest)super.clearHeaders();
    }

    @Override
    public GetSystemDescriptorRequest
    addCookie(Cookie cookie)
    {
        return (GetSystemDescriptorRequest)super.addCookie(cookie);
    }

    @Override
    public GetSystemDescriptorRequest
    clearCookies()
    {
        return (GetSystemDescriptorRequest)super.clearCookies();
    }
}

//////////////////////////////////////////////////////////////////////////////
