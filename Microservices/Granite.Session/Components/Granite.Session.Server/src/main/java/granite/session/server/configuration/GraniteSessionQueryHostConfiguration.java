//////////////////////////////////////////////////////////////////////////////
// GraniteSessionQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.configuration;

import granite.foundation.core.configuration.GraniteIndividualQueryHostConfiguration;
import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import jakarta.persistence.EntityManagerFactory;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.filter.CommonsRequestLoggingFilter;
import strata.foundation.spring.inject.SingletonScoped;

@Configuration
@Import({
    GraniteSessionQueryModule.class})
public
class GraniteSessionQueryHostConfiguration
    extends GraniteIndividualQueryHostConfiguration
{
    @Bean
    @SingletonScoped
    public ApplicationRolesManager
    applicationRoles()
    {
        return new GraniteApplicationRolesManagerSupplier().get();
    }

    @Bean
    @SingletonScoped
    public InitializingBean
    applicationRolesStartupLog(ApplicationRolesManager roles)
    {
        return
            () ->
                LogManager
                    .getLogger(getClass())
                    .info(
                        "application role catalog: {} (default {})",
                        roles.getRoleNames(),
                        roles.getDefaultRole());
    }

    @Bean
    @SingletonScoped
    public InitializingBean
    schemaInitializer(EntityManagerFactory factory)
    {
        return new GraniteSessionDefaults().schemaInitializer(factory);
    }

    @Override
    protected CommonsRequestLoggingFilter
    createRequestLoggingFilter()
    {
        return new TokenPathRedactingRequestLoggingFilter();
    }
}

//////////////////////////////////////////////////////////////////////////////
