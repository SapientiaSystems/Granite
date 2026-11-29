//////////////////////////////////////////////////////////////////////////////
// SessionCookies.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.platform;

import granite.foundation.core.security.GraniteCookieNames;
import org.springframework.http.ResponseCookie;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public
class SessionCookies
{
    private static final Duration LOGIN_LIFETIME   = Duration.ofMinutes(5);
    private static final Duration PENDING_LIFETIME = Duration.ofMinutes(15);

    private final GraniteCookieNames names;

    public
    SessionCookies(GraniteCookieNames names)
    {
        this.names = Objects.requireNonNull(names,"names");
    }

    public String
    issue(String handle,Instant expires,Instant now)
    {
        ResponseCookie.ResponseCookieBuilder builder = builder(handle);

        if (expires != null)
            builder.maxAge(Math.max(1L,Duration.between(now,expires).getSeconds()));

        return builder.build().toString();
    }

    public String
    clear()
    {
        return builder("").maxAge(0).build().toString();
    }

    public String
    issueLogin(String transactionId)
    {
        return loginBuilder(transactionId).maxAge(LOGIN_LIFETIME).build().toString();
    }

    public String
    clearLogin()
    {
        return loginBuilder("").maxAge(0).build().toString();
    }

    public String
    issuePending(String transactionId)
    {
        return pendingBuilder(transactionId).maxAge(PENDING_LIFETIME).build().toString();
    }

    public String
    clearPending()
    {
        return pendingBuilder("").maxAge(0).build().toString();
    }

    public String
    getSessionName() { return names.getSession(); }

    public String
    getDeviceName() { return names.getDevice(); }

    public String
    getLoginName() { return names.getLogin(); }

    public String
    getPendingName() { return names.getPending(); }

    private ResponseCookie.ResponseCookieBuilder
    builder(String value)
    {
        return names.hostCookie(names.getSession(),value).httpOnly(true).sameSite("Strict");
    }

    private ResponseCookie.ResponseCookieBuilder
    loginBuilder(String value)
    {
        return names.hostCookie(names.getLogin(),value).httpOnly(true).sameSite("Lax");
    }

    private ResponseCookie.ResponseCookieBuilder
    pendingBuilder(String value)
    {
        return names.hostCookie(names.getPending(),value).httpOnly(true).sameSite("Strict");
    }
}

//////////////////////////////////////////////////////////////////////////////
