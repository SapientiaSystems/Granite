//////////////////////////////////////////////////////////////////////////////
// TwoFactorContactTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.security;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class TwoFactorContactTest
{
    @Test
    public void
    emailIsTheDefaultMethod()
    {
        TwoFactorContact contact = TwoFactorContact.from(Map.of("email","jane@example.com"));

        assertEquals(TwoFactorMethod.EMAIL,contact.getMethod());
        assertEquals("jane@example.com",contact.getDestination());
        assertEquals("j•••@example.com",contact.getMaskedDestination());
    }

    @Test
    public void
    textUsesThePhone()
    {
        TwoFactorContact contact =
            TwoFactorContact.from(Map.of("twoFactorMethod","text","phone","+15551234567"));

        assertEquals(TwoFactorMethod.TEXT,contact.getMethod());
        assertEquals("+15551234567",contact.getDestination());
        assertEquals("+••••••4567",contact.getMaskedDestination());
    }

    @Test
    public void
    missingOrInvalidContactIsRejected()
    {
        assertEquals(
            "email is required for two-factor method EMAIL",
            assertThrows(InvalidTwoFactorContactException.class,() -> TwoFactorContact.from(null)).getMessage());
        assertThrows(InvalidTwoFactorContactException.class,() -> TwoFactorContact.from(Map.of("email","not-an-address")));
        assertThrows(
            InvalidTwoFactorContactException.class,
            () -> TwoFactorContact.from(Map.of("twoFactorMethod","TEXT","email","jane@example.com")));
        assertThrows(
            InvalidTwoFactorContactException.class,
            () -> TwoFactorContact.from(Map.of("twoFactorMethod","TEXT","phone","5551234567")));
        assertEquals(
            "twoFactorMethod must be EMAIL or TEXT",
            assertThrows(
                InvalidTwoFactorContactException.class,
                () -> TwoFactorContact.from(Map.of("twoFactorMethod","PIGEON","email","jane@example.com")))
                .getMessage());
    }

    @Test
    public void
    blankValuesCountAsMissing()
    {
        Map<String,Object> values = new HashMap<>();

        values.put("email","  ");
        assertThrows(InvalidTwoFactorContactException.class,() -> TwoFactorContact.from(values));
    }

    @Test
    public void
    settingsDefaultToOff()
    {
        TwoFactorSettings settings = TwoFactorSettings.from(new MockEnvironment());

        assertFalse(settings.isEnabled());
        assertFalse(settings.isRequiredFor("admin"));
        assertTrue(settings.getExemptUsers().isEmpty());
    }

    @Test
    public void
    exemptUsersSkipOnlyTheCode()
    {
        TwoFactorSettings settings =
            TwoFactorSettings.from(
                new MockEnvironment()
                    .withProperty(TwoFactorSettings.ENABLED,"true")
                    .withProperty(TwoFactorSettings.EXEMPT_USERS," guest , kiosk ,"));

        assertEquals(Set.of("guest","kiosk"),settings.getExemptUsers());
        assertTrue(settings.isExempt("guest"));
        assertFalse(settings.isRequiredFor("guest"));
        assertTrue(settings.isRequiredFor("admin"));
        assertFalse(settings.isExempt(null));
    }
}

//////////////////////////////////////////////////////////////////////////////
