//////////////////////////////////////////////////////////////////////////////
// GraniteClientQueryHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.client.server.configuration;

import granite.client.server.application.ClientIdGenerator;
import granite.client.server.platform.JwtCallerSubject;
import granite.foundation.core.configuration.GraniteIndividualQueryHostConfiguration;
import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import strata.foundation.spring.inject.SingletonScoped;

import java.util.Optional;
import java.util.function.Supplier;

@Configuration
@Import({
    GraniteClientQueryModule.class})
public
class GraniteClientQueryHostConfiguration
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
    public ClientIdGenerator
    clientIdGenerator(Environment environment)
    {
        return
            new ClientIdGenerator(
                environment.getProperty(ClientIdGenerator.PREFIX_PROPERTY,ClientIdGenerator.DEFAULT_PREFIX));
    }

    @Bean
    @SingletonScoped
    public Supplier<Optional<String>>
    clientCallerSubject()
    {
        return new JwtCallerSubject();
    }
}

//////////////////////////////////////////////////////////////////////////////
