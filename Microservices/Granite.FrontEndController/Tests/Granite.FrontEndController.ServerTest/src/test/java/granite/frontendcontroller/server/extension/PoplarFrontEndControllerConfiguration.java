//////////////////////////////////////////////////////////////////////////////
// PoplarFrontEndControllerConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.extension;

import granite.frontendcontroller.server.application.GraniteFrontEndControllerContext;
import granite.frontendcontroller.server.configuration.GraniteMockClientsConfiguration;
import granite.frontendcontroller.service.requestreply.IGraniteFrontEndControllerService;
import org.springframework.context.annotation.Configuration;

@Configuration
public
class PoplarFrontEndControllerConfiguration
    extends GraniteMockClientsConfiguration
{
    public static final String GREETING = "Welcome to Poplar";

    @Override
    protected IGraniteFrontEndControllerService
    createService(GraniteFrontEndControllerContext context)
    {
        return new PoplarFrontEndControllerService(context,GREETING);
    }
}

//////////////////////////////////////////////////////////////////////////////
