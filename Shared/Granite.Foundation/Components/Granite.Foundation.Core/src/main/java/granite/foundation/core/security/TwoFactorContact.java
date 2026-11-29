//////////////////////////////////////////////////////////////////////////////
// TwoFactorContact.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.security;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public
class TwoFactorContact
{
    public static final String METHOD_KEY = "twoFactorMethod";
    public static final String EMAIL_KEY  = "email";
    public static final String PHONE_KEY  = "phone";

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^\\+[0-9]{8,15}$");
    private static final int     MAX_EMAIL_LENGTH = 254;

    private final TwoFactorMethod method;
    private final String          destination;

    public
    TwoFactorContact(TwoFactorMethod method,String destination)
    {
        this.method      = Objects.requireNonNull(method,"method");
        this.destination = Objects.requireNonNull(destination,"destination");
    }

    public TwoFactorMethod
    getMethod() { return method; }

    public String
    getDestination() { return destination; }

    public String
    getMaskedDestination()
    {
        return method == TwoFactorMethod.EMAIL ? maskEmail(destination) : maskPhone(destination);
    }

    public static TwoFactorContact
    from(Map<String,?> values)
    {
        Map<String,?> source = values == null ? Map.of() : values;
        TwoFactorMethod method = parseMethod(source.get(METHOD_KEY));

        if (method == TwoFactorMethod.EMAIL)
        {
            String email = text(source.get(EMAIL_KEY));

            if (email == null)
                throw new InvalidTwoFactorContactException(EMAIL_KEY + " is required for two-factor method EMAIL");

            if (email.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches())
                throw new InvalidTwoFactorContactException(EMAIL_KEY + " is not a valid email address");

            return new TwoFactorContact(method,email);
        }

        String phone = text(source.get(PHONE_KEY));

        if (phone == null)
            throw new InvalidTwoFactorContactException(PHONE_KEY + " is required for two-factor method TEXT");

        if (!PHONE.matcher(phone).matches())
            throw new InvalidTwoFactorContactException(PHONE_KEY + " must be an E.164 number such as +15551234567");

        return new TwoFactorContact(method,phone);
    }

    private static TwoFactorMethod
    parseMethod(Object value)
    {
        String text = text(value);

        if (text == null)
            return TwoFactorMethod.EMAIL;

        try
        {
            return TwoFactorMethod.valueOf(text.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e)
        {
            throw new InvalidTwoFactorContactException(METHOD_KEY + " must be EMAIL or TEXT");
        }
    }

    private static String
    text(Object value)
    {
        if (value == null)
            return null;

        String text = value.toString().trim();

        return text.isEmpty() ? null : text;
    }

    private static String
    maskEmail(String email)
    {
        int at = email.indexOf('@');

        return email.charAt(0) + "•••" + email.substring(at);
    }

    private static String
    maskPhone(String phone)
    {
        return "+••••••" + phone.substring(phone.length() - 4);
    }
}

//////////////////////////////////////////////////////////////////////////////
