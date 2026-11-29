//////////////////////////////////////////////////////////////////////////////
// NotificationReceivers.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.notification;

import strata.foundation.core.configuration.IConfiguration;
import strata.outbox.core.receiver.EmailMessageOutboxEventReceiver;
import strata.outbox.core.receiver.IOutboxEventReceiver;
import strata.outbox.core.receiver.TextMessageOutboxEventReceiver;
import strata.server.core.inject.SecureEmailConfigurationProvider;
import strata.server.core.inject.SecureTextingConfigurationProvider;
import strata.server.core.notification.IEmailMessage;
import strata.server.core.notification.ITextMessage;
import strata.server.core.notification.JavaMailMessageSender;
import strata.server.core.notification.TeleSignMessageSender;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public
class NotificationReceivers
{
    public static final String EMAIL_ENABLED = "granite.outbox.notifications.email.enabled";
    public static final String TEXT_ENABLED  = "granite.outbox.notifications.text.enabled";

    private final IConfiguration configuration;

    public
    NotificationReceivers(IConfiguration configuration)
    {
        this.configuration = Objects.requireNonNull(configuration,"configuration");
    }

    public boolean
    isEmailEnabled() { return isEnabled(EMAIL_ENABLED); }

    public boolean
    isTextEnabled() { return isEnabled(TEXT_ENABLED); }

    public Map<String,IOutboxEventReceiver>
    get()
    {
        Map<String,IOutboxEventReceiver> receivers = new LinkedHashMap<>();

        if (isEmailEnabled())
            receivers.put(
                IEmailMessage.class.getSimpleName(),
                new EmailMessageOutboxEventReceiver(
                    new JavaMailMessageSender(
                        new SecureEmailConfigurationProvider(new MailConfiguration(configuration)))));

        if (isTextEnabled())
            receivers.put(
                ITextMessage.class.getSimpleName(),
                new TextMessageOutboxEventReceiver(
                    new TeleSignMessageSender(new SecureTextingConfigurationProvider(configuration))));

        return receivers;
    }

    private boolean
    isEnabled(String key)
    {
        return
            configuration.hasProperty(key) &&
            Boolean.parseBoolean(configuration.getProperty(key).trim());
    }
}

//////////////////////////////////////////////////////////////////////////////
