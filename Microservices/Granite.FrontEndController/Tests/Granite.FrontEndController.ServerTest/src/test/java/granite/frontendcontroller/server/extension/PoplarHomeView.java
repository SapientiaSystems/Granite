//////////////////////////////////////////////////////////////////////////////
// PoplarHomeView.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.extension;

import granite.frontendcontroller.server.control.IOutputAction;
import granite.frontendcontroller.service.requestreply.GetHomeOutputRequest;
import granite.frontendcontroller.service.requestreply.HomeOutput;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class PoplarHomeView
    implements IOutputAction<GetHomeOutputRequest,HomeOutput>
{
    private final String greeting;

    public
    PoplarHomeView(String greeting)
    {
        this.greeting = greeting;
    }

    @Override
    public CompletionStage<HomeOutput>
    apply(GetHomeOutputRequest request)
    {
        return
            CompletableFuture.completedFuture(
                new PoplarHomeOutput()
                    .setGreeting(greeting)
                    .setSource(request.getSource())
                    .setDestination(request.getDestination()));
    }
}

//////////////////////////////////////////////////////////////////////////////
