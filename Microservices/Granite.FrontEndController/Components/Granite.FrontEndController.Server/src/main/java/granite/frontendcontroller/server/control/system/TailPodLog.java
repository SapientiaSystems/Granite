//////////////////////////////////////////////////////////////////////////////
// TailPodLog.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.system;

import granite.frontendcontroller.server.application.GraniteHelpServiceClients;
import granite.frontendcontroller.server.control.IInputAction;
import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.SystemInput;
import granite.frontendcontroller.service.requestreply.SystemOutput;
import granite.systemdescriptor.service.requestreply.GetPodLogReply;
import granite.systemdescriptor.service.requestreply.GetPodLogRequest;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class TailPodLog
    implements IInputAction<SystemInput,SystemOutput>
{
    public static final String NOT_AUTHORIZED = "only administrators can tail pod logs";
    public static final String NO_POD         = "select a pod to tail its log";

    private final GraniteHelpServiceClients clients;
    private final SystemLoader              loader;
    private final SessionRequestContext     context;
    private final Clock                     clock;

    public
    TailPodLog(GraniteHelpServiceClients clients,SystemLoader loader,SessionRequestContext context,Clock clock)
    {
        this.clients = clients;
        this.loader  = loader;
        this.context = context;
        this.clock   = clock;
    }

    @Override
    public CompletionStage<SystemOutput>
    apply(SystemInput input)
    {
        if (context.getCallerUserId().isEmpty())
            return failed(input,InitializeSystemView.NOT_AUTHENTICATED);

        if (!loader.canRediscover(context.getCallerAuthorities()))
            return failed(input,NOT_AUTHORIZED);

        if (input.getPod() == null || input.getPod().isBlank())
            return failed(input,NO_POD);

        CompletionStage<GetPodLogReply> stage;

        try
        {
            stage =
                clients
                    .getSystemDescriptorQueryClient()
                    .getPodLog(
                        new GetPodLogRequest()
                            .setPod(input.getPod())
                            .setContainer(input.getContainer())
                            .setPrevious(input.isPrevious())
                            .setSinceTime(input.getSinceTime())
                            .setTailLines(input.getTailLines()));
        }
        catch (RuntimeException e)
        {
            stage = CompletableFuture.failedFuture(e);
        }

        return
            stage
                .toCompletableFuture()
                .handle(
                    (reply,error) ->
                    {
                        SystemOutput output = output(input);

                        if (error != null)
                            return output.setFailureMessages(new ArrayList<>(List.of(failure(error.getMessage()))));

                        if (reply == null || !reply.isSuccess())
                            return output.setFailureMessages(new ArrayList<>(List.of(failure(reply == null ? null : reply.getFailureMessage()))));

                        return output.setPodLog(reply.getLog());
                    });
    }

    private CompletionStage<SystemOutput>
    failed(SystemInput input,String message)
    {
        return CompletableFuture.completedFuture(output(input).setFailureMessages(new ArrayList<>(List.of(message))));
    }

    private SystemOutput
    output(SystemInput input)
    {
        boolean admin = loader.canRediscover(context.getCallerAuthorities());

        return
            new SystemOutput()
                .setCanRediscover(admin)
                .setCanTailPodLogs(admin)
                .setGenerated(clock.instant().toString())
                .setUserId(context.getCallerUserId().orElse(null))
                .setSource(input.getSource())
                .setCommand(input.getCommand())
                .setDestination(input.getDestination().orElse(null));
    }

    private static String
    failure(String message)
    {
        return "Unable to tail the pod log: " + (message == null || message.isBlank() ? "unknown error" : message);
    }
}

//////////////////////////////////////////////////////////////////////////////
