//////////////////////////////////////////////////////////////////////////////
// InitializeSystemView.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.system;

import granite.frontendcontroller.server.control.IOutputAction;
import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.GetSystemOutputRequest;
import granite.frontendcontroller.service.requestreply.SystemOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class InitializeSystemView
    implements IOutputAction<GetSystemOutputRequest,SystemOutput>
{
    public static final String NOT_AUTHENTICATED = "not authenticated";

    private final SystemLoader          loader;
    private final SessionRequestContext context;

    public
    InitializeSystemView(SystemLoader loader,SessionRequestContext context)
    {
        this.loader  = loader;
        this.context = context;
    }

    @Override
    public CompletionStage<SystemOutput>
    apply(GetSystemOutputRequest request)
    {
        CompletionStage<SystemOutput> output =
            context.getCallerUserId().isEmpty()
                ? CompletableFuture.completedFuture(new SystemOutput().setFailureMessages(new ArrayList<>(List.of(NOT_AUTHENTICATED))))
                : loader.load(context.getCallerAuthorities(),List.of());

        return
            output.thenApply(
                result ->
                    result
                        .setUserId(context.getCallerUserId().orElse(null))
                        .setSource(request.getSource())
                        .setCommand(request.getCommand())
                        .setDestination(request.getDestination()));
    }
}

//////////////////////////////////////////////////////////////////////////////
