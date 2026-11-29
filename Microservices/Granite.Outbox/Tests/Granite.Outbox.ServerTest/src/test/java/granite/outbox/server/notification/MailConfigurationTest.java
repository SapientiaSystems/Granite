//////////////////////////////////////////////////////////////////////////////
// MailConfigurationTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.notification;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import strata.foundation.core.collection.Pair;
import strata.foundation.core.configuration.IConfiguration;
import strata.server.core.inject.SecureEmailConfigurationProvider;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class MailConfigurationTest
{
    @Test
    public void
    blankMailSettingsAreTreatedAsUnset()
    {
        IConfiguration configuration = new MailConfiguration(configuration(properties(" ")));

        assertFalse(configuration.hasProperty("mail.smtp.ssl.trust"));
        assertNull(configuration.getProperty("mail.smtp.ssl.trust"));
        assertEquals("fallback",configuration.getProperty("mail.smtp.ssl.trust","fallback"));
        assertFalse(keys(configuration).containsKey("mail.smtp.ssl.trust"));
        assertTrue(configuration.hasProperty("other.blank"));
        assertFalse(
            new SecureEmailConfigurationProvider(configuration).get().containsKey("mail.smtp.ssl.trust"));
    }

    @Test
    public void
    setMailSettingsPassThrough()
    {
        IConfiguration configuration = new MailConfiguration(configuration(properties("smtp.example.com")));

        assertTrue(configuration.hasProperty("mail.smtp.ssl.trust"));
        assertEquals("smtp.example.com",keys(configuration).get("mail.smtp.ssl.trust"));
        assertEquals(
            "smtp.example.com",
            new SecureEmailConfigurationProvider(configuration).get().get("mail.smtp.ssl.trust"));
    }

    private static Map<String,String>
    properties(String trust)
    {
        Map<String,String> properties = new LinkedHashMap<>();

        properties.put("mail.smtp.host","smtp.example.com");
        properties.put("mail.smtp.port","587");
        properties.put("mail.smtp.user","user");
        properties.put("mail.smtp.password","unused");
        properties.put("mail.smtp.ssl.trust",trust);
        properties.put("other.blank","");
        return properties;
    }

    private static Map<String,Object>
    keys(IConfiguration configuration)
    {
        return configuration.stream().collect(Collectors.toMap(Pair::getFirst,Pair::getSecond));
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
        Mockito
            .when(configuration.getProperty(Mockito.anyString(),Mockito.anyString()))
            .thenAnswer(
                invocation ->
                    properties.getOrDefault(invocation.<String>getArgument(0),invocation.<String>getArgument(1)));
        Mockito
            .when(configuration.stream())
            .thenAnswer(
                invocation ->
                    properties
                        .entrySet()
                        .stream()
                        .map(entry -> Pair.<String,Object>of(entry.getKey(),entry.getValue())));
        return configuration;
    }
}

//////////////////////////////////////////////////////////////////////////////
