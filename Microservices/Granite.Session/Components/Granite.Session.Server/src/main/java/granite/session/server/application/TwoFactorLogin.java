//////////////////////////////////////////////////////////////////////////////
// TwoFactorLogin.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import granite.foundation.core.security.InvalidTwoFactorContactException;
import granite.foundation.core.security.TwoFactorContact;
import granite.foundation.core.security.TwoFactorMethod;
import granite.foundation.core.security.TwoFactorSettings;
import granite.session.server.domain.IPendingLoginRepository;
import strata.foundation.core.value.EmailAddress;
import strata.foundation.core.value.PhoneNumber;
import strata.server.core.notification.IEmailMessageSender;
import strata.server.core.notification.ITextMessageSender;
import strata.server.core.notification.SimpleEmailMessage;
import strata.server.core.notification.SimpleTextMessage;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public
class TwoFactorLogin
{
    public static final int CODE_DIGITS = 6;

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int    CODE_BOUND     = 1_000_000;

    private final IPendingLoginRepository repository;
    private final TwoFactorSettings       settings;
    private final TwoFactorLoginSettings  loginSettings;
    private final IEmailMessageSender     emailSender;
    private final ITextMessageSender      textSender;
    private final SecureRandom            random;

    public
    TwoFactorLogin(
        IPendingLoginRepository repository,
        TwoFactorSettings       settings,
        TwoFactorLoginSettings  loginSettings,
        IEmailMessageSender     emailSender,
        ITextMessageSender      textSender)
    {
        this.repository    = repository;
        this.settings      = settings != null ? settings : TwoFactorSettings.disabled();
        this.loginSettings = loginSettings != null ? loginSettings : new TwoFactorLoginSettings();
        this.emailSender   = emailSender;
        this.textSender    = textSender;
        this.random        = new SecureRandom();
    }

    public static TwoFactorLogin
    disabled()
    {
        return new TwoFactorLogin(null,TwoFactorSettings.disabled(),new TwoFactorLoginSettings(),null,null);
    }

    public boolean
    isRequiredFor(String userName)
    {
        return settings.isRequiredFor(userName);
    }

    public IPendingLoginRepository
    getRepository() { return repository; }

    public TwoFactorSettings
    getSettings() { return settings; }

    public TwoFactorLoginSettings
    getLoginSettings() { return loginSettings; }

    public String
    generateCode()
    {
        return String.format(Locale.ROOT,"%0" + CODE_DIGITS + "d",random.nextInt(CODE_BOUND));
    }

    public String
    codeHash(String transactionId,String code)
    {
        Objects.requireNonNull(transactionId,"transactionId");
        Objects.requireNonNull(code,"code");

        try
        {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);

            mac.init(new SecretKeySpec(transactionId.getBytes(StandardCharsets.UTF_8),HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(code.getBytes(StandardCharsets.UTF_8)));
        }
        catch (GeneralSecurityException e)
        {
            throw new IllegalStateException(HMAC_ALGORITHM + " is not available",e);
        }
    }

    public boolean
    matches(String storedHash,String transactionId,String code)
    {
        if (storedHash == null)
            return false;

        return
            MessageDigest.isEqual(
                storedHash.getBytes(StandardCharsets.US_ASCII),
                codeHash(transactionId,code).getBytes(StandardCharsets.US_ASCII));
    }

    public LoginCodeMessage
    prepare(TwoFactorContact contact,String code)
    {
        String text = loginSettings.formatMessage(code);

        try
        {
            if (contact.getMethod() == TwoFactorMethod.EMAIL)
                return
                    new LoginCodeMessage(
                        new SimpleEmailMessage(
                            EmailAddress.of(loginSettings.getEmailFrom()),
                            Set.of(EmailAddress.of(contact.getDestination())),
                            loginSettings.getEmailSubject(),
                            text,
                            List.of()));

            return
                new LoginCodeMessage(
                    new SimpleTextMessage(
                        Set.of(PhoneNumber.of(contact.getDestination())),
                        text));
        }
        catch (IllegalArgumentException e)
        {
            throw new InvalidTwoFactorContactException("two-factor destination is not deliverable");
        }
    }

    public void
    send(LoginCodeMessage message)
    {
        if (message.getEmail() != null)
        {
            if (emailSender == null)
                throw new IllegalStateException("no email sender for login codes");

            emailSender.send(message.getEmail());
            return;
        }

        if (textSender == null)
            throw new IllegalStateException("no text sender for login codes");

        textSender.send(message.getText());
    }
}

//////////////////////////////////////////////////////////////////////////////
