//////////////////////////////////////////////////////////////////////////////
// MergeSessionValuesRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceRequest;
import strata.foundation.core.transfer.Cookie;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public
class MergeSessionValuesRequest
    extends AbstractServiceRequest
{
    private Long               sessionId;
    private Map<String,Object> values;

    public
    MergeSessionValuesRequest()
    {
        super();
        sessionId = null;
        values = null;
    }

    @Override
    public MergeSessionValuesRequest
    setRequestId(UUID requestId)
    {
        return (MergeSessionValuesRequest)super.setRequestId(requestId);
    }

    @Override
    public MergeSessionValuesRequest
    setTimestamp(Instant timestamp)
    {
        return (MergeSessionValuesRequest)super.setTimestamp(timestamp);
    }

    @Override
    public MergeSessionValuesRequest
    addHeader(String name,Object value)
    {
        return (MergeSessionValuesRequest)super.addHeader(name,value);
    }

    @Override
    public MergeSessionValuesRequest
    clearHeaders()
    {
        return (MergeSessionValuesRequest)super.clearHeaders();
    }

    @Override
    public MergeSessionValuesRequest
    addCookie(Cookie cookie)
    {
        return (MergeSessionValuesRequest)super.addCookie(cookie);
    }

    @Override
    public MergeSessionValuesRequest
    clearCookies()
    {
        return (MergeSessionValuesRequest)super.clearCookies();
    }

    public MergeSessionValuesRequest
    setSessionId(Long id)
    {
        sessionId = id;
        return this;
    }

    public Long
    getSessionId() { return sessionId; }

    public MergeSessionValuesRequest
    setValues(Map<String,Object> entries)
    {
        values = entries;
        return this;
    }

    public Map<String,Object>
    getValues() { return values; }
}

//////////////////////////////////////////////////////////////////////////////
