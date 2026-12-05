//////////////////////////////////////////////////////////////////////////////
// GraniteIndividualCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.outbox.core.repository.RequestScopedRepositoryConfiguration;

@Configuration
@Import({RequestScopedRepositoryConfiguration.class})
public abstract
class GraniteIndividualCommandHostConfiguration
    extends GraniteHostConfiguration {}

//////////////////////////////////////////////////////////////////////////////
