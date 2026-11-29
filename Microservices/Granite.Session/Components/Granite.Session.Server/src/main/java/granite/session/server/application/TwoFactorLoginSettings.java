//////////////////////////////////////////////////////////////////////////////
// TwoFactorLoginSettings.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import org.springframework.core.env.PropertyResolver;
import strata.foundation.core.value.EmailAddress;

import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Objects;

public
class TwoFactorLoginSettings
{
    public static final String CODE_LIFETIME = "granite.two-factor.code-lifetime";
    public static final String MAX_ATTEMPTS  = "granite.two-factor.max-attempts";
    public static final String EMAIL_FROM    = "granite.two-factor.email.from";
    public static final String EMAIL_SUBJECT = "granite.two-factor.email.subject";
    public static final String MESSAGE       = "granite.two-factor.message";

    public static final Duration DEFAULT_CODE_LIFETIME = Duration.ofMinutes(5);
    public static final int      DEFAULT_MAX_ATTEMPTS  = 5;
    public static final String   DEFAULT_EMAIL_FROM    = "no-reply@granite.local";
    public static final String   DEFAULT_EMAIL_SUBJECT = "Granite security code";
    public static final String   DEFAULT_MESSAGE       =
        "Your Granite security code is {code}. It expires in {minutes} minutes.";

    public static final String CODE_PLACEHOLDER    = "{code}";
    public static final String MINUTES_PLACEHOLDER = "{minutes}";

    private static final Duration MIN_CODE_LIFETIME  = Duration.ofMinutes(1);
    private static final Duration MAX_CODE_LIFETIME  = Duration.ofMinutes(15);
    private static final int      MIN_ATTEMPTS       = 1;
    private static final int      MAX_ATTEMPTS_LIMIT = 10;

    private Duration codeLifetime;
    private int      maxAttempts;
    private String   emailFrom;
    private String   emailSubject;
    private String   message;

    public
    TwoFactorLoginSettings()
    {
        codeLifetime = DEFAULT_CODE_LIFETIME;
        maxAttempts  = DEFAULT_MAX_ATTEMPTS;
        emailFrom    = DEFAULT_EMAIL_FROM;
        emailSubject = DEFAULT_EMAIL_SUBJECT;
        message      = DEFAULT_MESSAGE;
    }

    public TwoFactorLoginSettings
    setCodeLifetime(Duration value)
    {
        Objects.requireNonNull(value,CODE_LIFETIME);

        if (value.compareTo(MIN_CODE_LIFETIME) < 0 || value.compareTo(MAX_CODE_LIFETIME) > 0)
            throw new IllegalStateException(CODE_LIFETIME + " must be between PT1M and PT15M");

        codeLifetime = value;
        return this;
    }

    public TwoFactorLoginSettings
    setMaxAttempts(int value)
    {
        if (value < MIN_ATTEMPTS || value > MAX_ATTEMPTS_LIMIT)
            throw new IllegalStateException(MAX_ATTEMPTS + " must be between 1 and 10");

        maxAttempts = value;
        return this;
    }

    public TwoFactorLoginSettings
    setEmailFrom(String value)
    {
        if (value == null || value.isBlank())
            throw new IllegalStateException(EMAIL_FROM + " must be an email address");

        try
        {
            EmailAddress.of(value.trim());
        }
        catch (IllegalArgumentException e)
        {
            throw new IllegalStateException(EMAIL_FROM + " must be an email address");
        }

        emailFrom = value.trim();
        return this;
    }

    public TwoFactorLoginSettings
    setEmailSubject(String value)
    {
        if (value == null || value.isBlank())
            throw new IllegalStateException(EMAIL_SUBJECT + " must not be blank");

        emailSubject = value;
        return this;
    }

    public TwoFactorLoginSettings
    setMessage(String value)
    {
        if (value == null || !value.contains(CODE_PLACEHOLDER))
            throw new IllegalStateException(MESSAGE + " must contain " + CODE_PLACEHOLDER);

        message = value;
        return this;
    }

    public Duration
    getCodeLifetime() { return codeLifetime; }

    public int
    getMaxAttempts() { return maxAttempts; }

    public String
    getEmailFrom() { return emailFrom; }

    public String
    getEmailSubject() { return emailSubject; }

    public String
    getMessage() { return message; }

    public String
    formatMessage(String code)
    {
        return
            message
                .replace(MINUTES_PLACEHOLDER,Long.toString(codeLifetime.toMinutes()))
                .replace(CODE_PLACEHOLDER,code);
    }

    public static TwoFactorLoginSettings
    from(PropertyResolver properties)
    {
        return
            new TwoFactorLoginSettings()
                .setCodeLifetime(parseDuration(properties.getProperty(CODE_LIFETIME,DEFAULT_CODE_LIFETIME.toString())))
                .setMaxAttempts(parseInt(properties.getProperty(MAX_ATTEMPTS,Integer.toString(DEFAULT_MAX_ATTEMPTS))))
                .setEmailFrom(properties.getProperty(EMAIL_FROM,DEFAULT_EMAIL_FROM))
                .setEmailSubject(properties.getProperty(EMAIL_SUBJECT,DEFAULT_EMAIL_SUBJECT))
                .setMessage(properties.getProperty(MESSAGE,DEFAULT_MESSAGE));
    }

    private static Duration
    parseDuration(String value)
    {
        try
        {
            return Duration.parse(value.trim());
        }
        catch (DateTimeParseException e)
        {
            throw new IllegalStateException(CODE_LIFETIME + " must be an ISO-8601 duration such as PT5M");
        }
    }

    private static int
    parseInt(String value)
    {
        try
        {
            return Integer.parseInt(value.trim());
        }
        catch (NumberFormatException e)
        {
            throw new IllegalStateException(MAX_ATTEMPTS + " must be a whole number");
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
