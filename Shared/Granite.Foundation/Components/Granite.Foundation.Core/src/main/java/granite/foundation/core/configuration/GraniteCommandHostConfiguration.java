//////////////////////////////////////////////////////////////////////////////
// GraniteCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.configuration;

import org.springframework.context.annotation.Import;
import strata.outbox.core.repository.RequestScopedRepositoryConfiguration;

@Import({RequestScopedRepositoryConfiguration.class})
public abstract
class GraniteCommandHostConfiguration
    extends GraniteHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
