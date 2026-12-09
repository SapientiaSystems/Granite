//////////////////////////////////////////////////////////////////////////////
// PoplarFrontEndControllerService.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.extension;

import granite.frontendcontroller.server.application.GraniteFrontEndControllerContext;
import granite.frontendcontroller.server.application.GraniteFrontEndControllerService;
import granite.frontendcontroller.server.control.IOutputAction;
import granite.frontendcontroller.service.requestreply.GetHomeOutputRequest;
import granite.frontendcontroller.service.requestreply.HomeOutput;

public
class PoplarFrontEndControllerService
    extends GraniteFrontEndControllerService
{
    private final String greeting;

    public
    PoplarFrontEndControllerService(GraniteFrontEndControllerContext context,String greeting)
    {
        super(context);
        this.greeting = greeting;
    }

    @Override
    protected IOutputAction<GetHomeOutputRequest,HomeOutput>
    createHomeView()
    {
        return new PoplarHomeView(greeting);
    }
}

//////////////////////////////////////////////////////////////////////////////
