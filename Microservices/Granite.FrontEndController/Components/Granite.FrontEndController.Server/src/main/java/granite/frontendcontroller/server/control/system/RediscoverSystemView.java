//////////////////////////////////////////////////////////////////////////////
// RediscoverSystemView.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.system;

import granite.frontendcontroller.server.application.GraniteHelpServiceClients;
import granite.frontendcontroller.server.control.IInputAction;
import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.SystemInput;
import granite.frontendcontroller.service.requestreply.SystemOutput;
import granite.systemdescriptor.service.requestreply.DiscoverSystemDescriptorRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class RediscoverSystemView
    implements IInputAction<SystemInput,SystemOutput>
{
    public static final String NOT_AUTHORIZED = "only administrators can rediscover the system";

    private final GraniteHelpServiceClients clients;
    private final SystemLoader              loader;
    private final SessionRequestContext     context;

    public
    RediscoverSystemView(GraniteHelpServiceClients clients,SystemLoader loader,SessionRequestContext context)
    {
        this.clients = clients;
        this.loader  = loader;
        this.context = context;
    }

    @Override
    public CompletionStage<SystemOutput>
    apply(SystemInput input)
    {
        if (context.getCallerUserId().isEmpty())
            return
                CompletableFuture.completedFuture(
                    describe(new SystemOutput().setFailureMessages(new ArrayList<>(List.of(InitializeSystemView.NOT_AUTHENTICATED))),input));

        if (!loader.canRediscover(context.getCallerAuthorities()))
            return loader.load(context.getCallerAuthorities(),List.of(NOT_AUTHORIZED)).thenApply(output -> describe(output,input));

        List<String> failures = Collections.synchronizedList(new ArrayList<>());

        return
            discover(failures)
                .thenCompose(v -> loader.load(context.getCallerAuthorities(),failures))
                .thenApply(output -> describe(output,input));
    }

    private CompletableFuture<Void>
    discover(List<String> failures)
    {
        try
        {
            return
                clients
                    .getSystemDescriptorCommandClient()
                    .discoverSystemDescriptor(new DiscoverSystemDescriptorRequest())
                    .toCompletableFuture()
                    .handle(
                        (reply,error) ->
                        {
                            if (error != null)
                                failures.add("Unable to rediscover the system: " + error.getMessage());
                            else if (reply == null || !reply.isSuccess())
                                failures.add("Unable to rediscover the system: " + (reply == null ? "unknown error" : reply.getFailureMessage()));

                            return null;
                        });
        }
        catch (RuntimeException e)
        {
            failures.add("Unable to rediscover the system: " + e.getMessage());
            return CompletableFuture.completedFuture(null);
        }
    }

    private SystemOutput
    describe(SystemOutput output,SystemInput input)
    {
        return
            output
                .setUserId(context.getCallerUserId().orElse(null))
                .setSource(input.getSource())
                .setCommand(input.getCommand())
                .setDestination(input.getDestination().orElse(null));
    }
}

//////////////////////////////////////////////////////////////////////////////
