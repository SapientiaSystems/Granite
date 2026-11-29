//////////////////////////////////////////////////////////////////////////////
// VerifyLoginCodeRequest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceRequest;
import strata.foundation.core.transfer.Cookie;

import java.time.Instant;
import java.util.UUID;

public
class VerifyLoginCodeRequest
    extends AbstractServiceRequest
{
    private String transactionId;
    private String code;
    private String deviceId;

    public
    VerifyLoginCodeRequest()
    {
        super();
        transactionId = null;
        code          = null;
        deviceId      = null;
    }

    @Override
    public VerifyLoginCodeRequest
    setRequestId(UUID requestId)
    {
        return (VerifyLoginCodeRequest)super.setRequestId(requestId);
    }

    @Override
    public VerifyLoginCodeRequest
    setTimestamp(Instant timestamp)
    {
        return (VerifyLoginCodeRequest)super.setTimestamp(timestamp);
    }

    @Override
    public VerifyLoginCodeRequest
    addHeader(String name,Object value)
    {
        return (VerifyLoginCodeRequest)super.addHeader(name,value);
    }

    @Override
    public VerifyLoginCodeRequest
    clearHeaders()
    {
        return (VerifyLoginCodeRequest)super.clearHeaders();
    }

    @Override
    public VerifyLoginCodeRequest
    addCookie(Cookie cookie)
    {
        return (VerifyLoginCodeRequest)super.addCookie(cookie);
    }

    @Override
    public VerifyLoginCodeRequest
    clearCookies()
    {
        return (VerifyLoginCodeRequest)super.clearCookies();
    }

    public VerifyLoginCodeRequest
    setTransactionId(String transactionId)
    {
        this.transactionId = transactionId;
        return this;
    }

    public VerifyLoginCodeRequest
    setCode(String code)
    {
        this.code = code;
        return this;
    }

    public VerifyLoginCodeRequest
    setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
        return this;
    }

    public String
    getTransactionId() { return transactionId; }

    public String
    getCode() { return code; }

    public String
    getDeviceId() { return deviceId; }

    @Override
    public String
    toString()
    {
        return "VerifyLoginCodeRequest{requestId=" + getRequestId() + "}";
    }
}

//////////////////////////////////////////////////////////////////////////////
