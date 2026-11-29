//////////////////////////////////////////////////////////////////////////////
// TwoFactorSettings.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.security;

import org.springframework.core.env.PropertyResolver;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public
class TwoFactorSettings
{
    public static final String ENABLED      = "granite.two-factor.enabled";
    public static final String EXEMPT_USERS = "granite.two-factor.exempt-users";

    private final boolean     enabled;
    private final Set<String> exemptUsers;

    public
    TwoFactorSettings(boolean enabled,Set<String> exemptUsers)
    {
        this.enabled     = enabled;
        this.exemptUsers = Set.copyOf(Objects.requireNonNull(exemptUsers,"exemptUsers"));
    }

    public boolean
    isEnabled() { return enabled; }

    public Set<String>
    getExemptUsers() { return exemptUsers; }

    public boolean
    isExempt(String userName)
    {
        return userName != null && exemptUsers.contains(userName);
    }

    public boolean
    isRequiredFor(String userName)
    {
        return enabled && !isExempt(userName);
    }

    public static TwoFactorSettings
    disabled()
    {
        return new TwoFactorSettings(false,Set.of());
    }

    public static TwoFactorSettings
    from(PropertyResolver properties)
    {
        return
            new TwoFactorSettings(
                properties.getProperty(ENABLED,Boolean.class,false),
                split(properties.getProperty(EXEMPT_USERS,"")));
    }

    private static Set<String>
    split(String value)
    {
        Set<String> names = new LinkedHashSet<>();

        for (String name : value.split(","))
            if (!name.isBlank())
                names.add(name.trim());

        return names;
    }
}

//////////////////////////////////////////////////////////////////////////////
