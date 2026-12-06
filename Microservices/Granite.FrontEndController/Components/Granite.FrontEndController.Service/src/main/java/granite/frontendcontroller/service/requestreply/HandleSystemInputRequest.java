//////////////////////////////////////////////////////////////////////////////
// HandleSystemInputRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import strata.foundation.core.transfer.Cookie;
import strata.frontendcontroller.service.requestreply.HandleInputRequest;

import java.time.Instant;
import java.util.UUID;

public
class HandleSystemInputRequest
    extends HandleInputRequest<SystemInput>
{
    public
    HandleSystemInputRequest()
    {
        super();
    }

    @Override
    public HandleSystemInputRequest
    setRequestId(UUID requestId)
    {
        return (HandleSystemInputRequest)super.setRequestId(requestId);
    }

    @Override
    public HandleSystemInputRequest
    setTimestamp(Instant timestamp)
    {
        return (HandleSystemInputRequest)super.setTimestamp(timestamp);
    }

    @Override
    public HandleSystemInputRequest
    addHeader(String name,Object value)
    {
        return (HandleSystemInputRequest)super.addHeader(name,value);
    }

    @Override
    public HandleSystemInputRequest
    clearHeaders()
    {
        return (HandleSystemInputRequest)super.clearHeaders();
    }

    @Override
    public HandleSystemInputRequest
    addCookie(Cookie cookie)
    {
        return (HandleSystemInputRequest)super.addCookie(cookie);
    }

    @Override
    public HandleSystemInputRequest
    clearCookies()
    {
        return (HandleSystemInputRequest)super.clearCookies();
    }

    @Override
    public HandleSystemInputRequest
    setInput(SystemInput input)
    {
        return (HandleSystemInputRequest)super.setInput(input);
    }
}

//////////////////////////////////////////////////////////////////////////////
