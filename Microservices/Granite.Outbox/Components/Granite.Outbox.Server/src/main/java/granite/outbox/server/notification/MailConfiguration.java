//////////////////////////////////////////////////////////////////////////////
// MailConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.notification;

import strata.foundation.core.collection.Pair;
import strata.foundation.core.configuration.IConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

public
class MailConfiguration
    implements IConfiguration
{
    private static final String MAIL_PREFIX = "mail.";

    private final IConfiguration delegate;

    public
    MailConfiguration(IConfiguration delegate)
    {
        this.delegate = Objects.requireNonNull(delegate,"delegate");
    }

    @Override
    public String
    getProperty(String key)
    {
        return isBlankMailSetting(key) ? null : delegate.getProperty(key);
    }

    @Override
    public String
    getProperty(String key,String defaultValue)
    {
        return isBlankMailSetting(key) ? defaultValue : delegate.getProperty(key,defaultValue);
    }

    @Override
    public Boolean
    getBooleanProperty(String key)
    {
        return isBlankMailSetting(key) ? null : delegate.getBooleanProperty(key);
    }

    @Override
    public Long
    getLongProperty(String key)
    {
        return isBlankMailSetting(key) ? null : delegate.getLongProperty(key);
    }

    @Override
    public Map<String,Object>
    getProperties(String... prefixes)
    {
        Map<String,Object> properties = new LinkedHashMap<>();

        for (Map.Entry<String,Object> entry : delegate.getProperties(prefixes).entrySet())
            if (!isBlankMailSetting(entry.getKey(),entry.getValue()))
                properties.put(entry.getKey(),entry.getValue());

        return properties;
    }

    @Override
    public boolean
    hasProperty(String key)
    {
        return !isBlankMailSetting(key) && delegate.hasProperty(key);
    }

    @Override
    public boolean
    hasBooleanProperty(String key)
    {
        return !isBlankMailSetting(key) && delegate.hasBooleanProperty(key);
    }

    @Override
    public boolean
    hasLongProperty(String key)
    {
        return !isBlankMailSetting(key) && delegate.hasLongProperty(key);
    }

    @Override
    public Stream<Pair<String,Object>>
    stream()
    {
        return
            delegate
                .stream()
                .filter(property -> !isBlankMailSetting(property.getFirst(),property.getSecond()));
    }

    private boolean
    isBlankMailSetting(String key)
    {
        return
            key != null &&
            key.startsWith(MAIL_PREFIX) &&
            delegate.hasProperty(key) &&
            isBlank(delegate.getProperty(key));
    }

    private boolean
    isBlankMailSetting(String key,Object value)
    {
        return key != null && key.startsWith(MAIL_PREFIX) && isBlank(value);
    }

    private boolean
    isBlank(Object value)
    {
        return value == null || value.toString().isBlank();
    }
}

//////////////////////////////////////////////////////////////////////////////
