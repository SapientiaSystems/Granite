//////////////////////////////////////////////////////////////////////////////
// NotificationReceiversTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.notification;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import strata.foundation.core.configuration.IConfiguration;
import strata.outbox.core.receiver.EmailMessageOutboxEventReceiver;
import strata.outbox.core.receiver.TextMessageOutboxEventReceiver;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class NotificationReceiversTest
{
    @Test
    public void
    offByDefault()
    {
        assertTrue(new NotificationReceivers(configuration(Map.of())).get().isEmpty());
        assertTrue(
            new NotificationReceivers(
                configuration(
                    Map.of(
                        NotificationReceivers.EMAIL_ENABLED,"false",
                        NotificationReceivers.TEXT_ENABLED,"false")))
                .get()
                .isEmpty());
    }

    @Test
    public void
    emailAndTextReceiversWhenEnabled()
    {
        Map<String,String> properties = new HashMap<>(mailAndTextKeys());

        properties.put(NotificationReceivers.EMAIL_ENABLED,"true");
        properties.put(NotificationReceivers.TEXT_ENABLED," true ");

        var receivers = new NotificationReceivers(configuration(properties)).get();

        assertEquals(Set.of("IEmailMessage","ITextMessage"),receivers.keySet());
        assertInstanceOf(EmailMessageOutboxEventReceiver.class,receivers.get("IEmailMessage"));
        assertInstanceOf(TextMessageOutboxEventReceiver.class,receivers.get("ITextMessage"));
    }

    @Test
    public void
    emailOnly()
    {
        Map<String,String> properties = new HashMap<>(mailAndTextKeys());

        properties.put(NotificationReceivers.EMAIL_ENABLED,"true");

        assertEquals(Set.of("IEmailMessage"),new NotificationReceivers(configuration(properties)).get().keySet());
    }

    @Test
    public void
    enabledEmailWithoutSmtpSettingsFailsAtStartup()
    {
        assertThrows(
            IllegalArgumentException.class,
            () -> new NotificationReceivers(configuration(Map.of(NotificationReceivers.EMAIL_ENABLED,"true"))).get());
    }

    private static Map<String,String>
    mailAndTextKeys()
    {
        return
            Map.of(
                "mail.smtp.host","smtp.example.com",
                "mail.smtp.port","587",
                "mail.smtp.user","user",
                "mail.smtp.password","unused",
                "telesign.customerId","customer",
                "telesign.apiKey","unused");
    }

    private static IConfiguration
    configuration(Map<String,String> properties)
    {
        IConfiguration configuration = Mockito.mock(IConfiguration.class);

        Mockito
            .when(configuration.hasProperty(Mockito.anyString()))
            .thenAnswer(invocation -> properties.containsKey(invocation.<String>getArgument(0)));
        Mockito
            .when(configuration.getProperty(Mockito.anyString()))
            .thenAnswer(invocation -> properties.get(invocation.<String>getArgument(0)));
        return configuration;
    }
}

//////////////////////////////////////////////////////////////////////////////
