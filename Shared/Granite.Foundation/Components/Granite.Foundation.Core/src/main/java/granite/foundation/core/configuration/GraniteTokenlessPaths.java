//////////////////////////////////////////////////////////////////////////////
// GraniteTokenlessPaths.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.configuration;

import java.util.List;

public
record GraniteTokenlessPaths(List<String> patterns)
{
    public
    GraniteTokenlessPaths
    {
        patterns = List.copyOf(patterns);
    }

    public static GraniteTokenlessPaths
    of(String... patterns)
    {
        return new GraniteTokenlessPaths(List.of(patterns));
    }
}

//////////////////////////////////////////////////////////////////////////////
