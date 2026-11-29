//////////////////////////////////////////////////////////////////////////////
// TwoFactorLoginSettingsTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import granite.foundation.core.security.TwoFactorSettings;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class TwoFactorLoginSettingsTest
{
    @Test
    public void
    defaultsApplyWithoutProperties()
    {
        TwoFactorLoginSettings settings = TwoFactorLoginSettings.from(new MockEnvironment());

        assertEquals(Duration.ofMinutes(5),settings.getCodeLifetime());
        assertEquals(5,settings.getMaxAttempts());
        assertEquals("no-reply@granite.local",settings.getEmailFrom());
        assertEquals("Granite security code",settings.getEmailSubject());
        assertEquals(
            "Your Granite security code is 012345. It expires in 5 minutes.",
            settings.formatMessage("012345"));
    }

    @Test
    public void
    propertiesAreRead()
    {
        TwoFactorLoginSettings settings =
            TwoFactorLoginSettings.from(
                new MockEnvironment()
                    .withProperty(TwoFactorLoginSettings.CODE_LIFETIME,"PT10M")
                    .withProperty(TwoFactorLoginSettings.MAX_ATTEMPTS,"3")
                    .withProperty(TwoFactorLoginSettings.EMAIL_FROM,"security@example.com")
                    .withProperty(TwoFactorLoginSettings.EMAIL_SUBJECT,"Your code")
                    .withProperty(TwoFactorLoginSettings.MESSAGE,"Code {code} ({minutes} min)"));

        assertEquals(Duration.ofMinutes(10),settings.getCodeLifetime());
        assertEquals(3,settings.getMaxAttempts());
        assertEquals("security@example.com",settings.getEmailFrom());
        assertEquals("Your code",settings.getEmailSubject());
        assertEquals("Code 999999 (10 min)",settings.formatMessage("999999"));
    }

    @Test
    public void
    codeLifetimeMustBeOneToFifteenMinutes()
    {
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.CODE_LIFETIME,"PT59S"));
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.CODE_LIFETIME,"PT16M"));
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.CODE_LIFETIME,"five minutes"));
        assertEquals(Duration.ofMinutes(1),from(TwoFactorLoginSettings.CODE_LIFETIME,"PT1M").getCodeLifetime());
        assertEquals(Duration.ofMinutes(15),from(TwoFactorLoginSettings.CODE_LIFETIME,"PT15M").getCodeLifetime());
    }

    @Test
    public void
    maxAttemptsMustBeOneToTen()
    {
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.MAX_ATTEMPTS,"0"));
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.MAX_ATTEMPTS,"11"));
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.MAX_ATTEMPTS,"many"));
        assertEquals(1,from(TwoFactorLoginSettings.MAX_ATTEMPTS,"1").getMaxAttempts());
        assertEquals(10,from(TwoFactorLoginSettings.MAX_ATTEMPTS,"10").getMaxAttempts());
    }

    @Test
    public void
    messageMustContainTheCode()
    {
        IllegalStateException thrown =
            assertThrows(
                IllegalStateException.class,
                () -> from(TwoFactorLoginSettings.MESSAGE,"Your code expires in {minutes} minutes."));

        assertTrue(thrown.getMessage().contains("{code}"));
    }

    @Test
    public void
    emailFromAndSubjectMustBeValid()
    {
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.EMAIL_FROM,"not an address"));
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.EMAIL_FROM," "));
        assertThrows(IllegalStateException.class,() -> from(TwoFactorLoginSettings.EMAIL_SUBJECT," "));
    }

    @Test
    public void
    codesAreSixDigitsAndHashedWithTheTransactionId()
    {
        TwoFactorLogin login = TwoFactorLogin.disabled();

        for (int i = 0; i < 200; i++)
            assertTrue(login.generateCode().matches("\\d{6}"));

        String hash = login.codeHash("transaction-1","123456");

        assertEquals(64,hash.length());
        assertEquals(hash,login.codeHash("transaction-1","123456"));
        assertNotEquals(hash,login.codeHash("transaction-2","123456"));
        assertNotEquals(hash,login.codeHash("transaction-1","123457"));
        assertTrue(login.matches(hash,"transaction-1","123456"));
        assertFalse(login.matches(hash,"transaction-1","654321"));
        assertFalse(login.matches(null,"transaction-1","123456"));
    }

    @Test
    public void
    disabledNeverRequiresACode()
    {
        TwoFactorLogin disabled = TwoFactorLogin.disabled();
        TwoFactorLogin enabled  =
            new TwoFactorLogin(null,new TwoFactorSettings(true,Set.of("guest")),null,null,null);

        assertFalse(disabled.isRequiredFor("alice"));
        assertTrue(enabled.isRequiredFor("alice"));
        assertFalse(enabled.isRequiredFor("guest"));
    }

    private TwoFactorLoginSettings
    from(String name,String value)
    {
        return TwoFactorLoginSettings.from(new MockEnvironment().withProperty(name,value));
    }
}

//////////////////////////////////////////////////////////////////////////////
