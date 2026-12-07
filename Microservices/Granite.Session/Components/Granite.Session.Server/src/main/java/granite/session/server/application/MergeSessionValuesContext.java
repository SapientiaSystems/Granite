//////////////////////////////////////////////////////////////////////////////
// MergeSessionValuesContext.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import granite.session.server.domain.Session;
import granite.session.service.requestreply.MergeSessionValuesRequest;

public
class MergeSessionValuesContext
{
    private MergeSessionValuesRequest request;
    private Session                   loaded;
    private String                    failureMessage;

    public
    MergeSessionValuesContext(MergeSessionValuesRequest req)
    {
        request        = req;
        loaded         = null;
        failureMessage = null;
    }

    public MergeSessionValuesContext
    setLoaded(Session value)
    {
        loaded = value;
        return this;
    }

    public MergeSessionValuesContext
    setFailureMessage(String value)
    {
        failureMessage = value;
        return this;
    }

    public MergeSessionValuesRequest
    getRequest() { return request; }

    public Long
    getSessionId() { return request.getSessionId(); }

    public Session
    getLoaded() { return loaded; }

    public String
    getFailureMessage() { return failureMessage; }

    public boolean
    isRefused() { return failureMessage != null; }
}

//////////////////////////////////////////////////////////////////////////////
