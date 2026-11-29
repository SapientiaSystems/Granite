//////////////////////////////////////////////////////////////////////////////
// LoginCodeMessage.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import strata.server.core.notification.IEmailMessage;
import strata.server.core.notification.ITextMessage;

public
class LoginCodeMessage
{
    private final IEmailMessage email;
    private final ITextMessage  text;

    public
    LoginCodeMessage(IEmailMessage email)
    {
        this.email = email;
        this.text  = null;
    }

    public
    LoginCodeMessage(ITextMessage text)
    {
        this.email = null;
        this.text  = text;
    }

    public IEmailMessage
    getEmail() { return email; }

    public ITextMessage
    getText() { return text; }

    @Override
    public String
    toString()
    {
        return "LoginCodeMessage{method=" + (email != null ? "EMAIL" : "TEXT") + "}";
    }
}

//////////////////////////////////////////////////////////////////////////////
