//////////////////////////////////////////////////////////////////////////////
// PendingLogin.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.domain;

import strata.server.core.entity.AbstractEntity;

import java.time.Instant;

public
class PendingLogin
    extends AbstractEntity<Long,PendingLogin>
{
    private String  hashedTransactionId;
    private Long    userId;
    private String  deviceId;
    private String  application;
    private String  method;
    private String  codeHash;
    private int     attempts;
    private Instant expires;

    public
    PendingLogin()
    {
        super();
        hashedTransactionId = null;
        userId              = null;
        deviceId            = null;
        application         = Session.DEFAULT_APPLICATION;
        method              = null;
        codeHash            = null;
        attempts            = 0;
        expires             = null;
    }

    public PendingLogin
    setHashedTransactionId(String hash)
    {
        hashedTransactionId = hash;
        return this;
    }

    public PendingLogin
    setUserId(Long value)
    {
        userId = value;
        return this;
    }

    public PendingLogin
    setDeviceId(String value)
    {
        deviceId = value;
        return this;
    }

    public PendingLogin
    setApplication(String value)
    {
        application = value == null || value.isBlank() ? Session.DEFAULT_APPLICATION : value;
        return this;
    }

    public PendingLogin
    setMethod(String value)
    {
        method = value;
        return this;
    }

    public PendingLogin
    setCodeHash(String value)
    {
        codeHash = value;
        return this;
    }

    public PendingLogin
    setAttempts(int value)
    {
        attempts = value;
        return this;
    }

    public PendingLogin
    setExpires(Instant value)
    {
        expires = value;
        return this;
    }

    public String
    getHashedTransactionId() { return hashedTransactionId; }

    public Long
    getUserId() { return userId; }

    public String
    getDeviceId() { return deviceId; }

    public String
    getApplication() { return application; }

    public String
    getMethod() { return method; }

    public String
    getCodeHash() { return codeHash; }

    public int
    getAttempts() { return attempts; }

    public Instant
    getExpires() { return expires; }

    public PendingLogin
    incrementAttempts()
    {
        attempts++;
        return this;
    }

    public boolean
    isExpired(Instant now)
    {
        return expires == null || !expires.isAfter(now);
    }

    @Override
    public String
    toString()
    {
        return
            "PendingLogin{id=" + getPrimaryId()
                + ",userId=" + userId
                + ",attempts=" + attempts
                + ",expires=" + expires
                + "}";
    }
}

//////////////////////////////////////////////////////////////////////////////
