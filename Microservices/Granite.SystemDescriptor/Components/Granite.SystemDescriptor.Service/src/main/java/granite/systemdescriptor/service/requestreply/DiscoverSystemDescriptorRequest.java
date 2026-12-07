//////////////////////////////////////////////////////////////////////////////
// DiscoverSystemDescriptorRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceRequest;
import strata.foundation.core.transfer.Cookie;

import java.time.Instant;
import java.util.UUID;

public
class DiscoverSystemDescriptorRequest
    extends AbstractServiceRequest
{
    public
    DiscoverSystemDescriptorRequest()
    {
        super();
    }

    @Override
    public DiscoverSystemDescriptorRequest
    setRequestId(UUID requestId)
    {
        return (DiscoverSystemDescriptorRequest)super.setRequestId(requestId);
    }

    @Override
    public DiscoverSystemDescriptorRequest
    setTimestamp(Instant timestamp)
    {
        return (DiscoverSystemDescriptorRequest)super.setTimestamp(timestamp);
    }

    @Override
    public DiscoverSystemDescriptorRequest
    addHeader(String name,Object value)
    {
        return (DiscoverSystemDescriptorRequest)super.addHeader(name,value);
    }

    @Override
    public DiscoverSystemDescriptorRequest
    clearHeaders()
    {
        return (DiscoverSystemDescriptorRequest)super.clearHeaders();
    }

    @Override
    public DiscoverSystemDescriptorRequest
    addCookie(Cookie cookie)
    {
        return (DiscoverSystemDescriptorRequest)super.addCookie(cookie);
    }

    @Override
    public DiscoverSystemDescriptorRequest
    clearCookies()
    {
        return (DiscoverSystemDescriptorRequest)super.clearCookies();
    }
}

//////////////////////////////////////////////////////////////////////////////
