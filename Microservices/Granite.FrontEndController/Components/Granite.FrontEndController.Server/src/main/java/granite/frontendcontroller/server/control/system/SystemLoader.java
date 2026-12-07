//////////////////////////////////////////////////////////////////////////////
// SystemLoader.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.system;

import granite.foundation.core.security.ApplicationRolesManager;
import granite.frontendcontroller.server.application.GraniteHelpServiceClients;
import granite.frontendcontroller.service.requestreply.SystemOutput;
import granite.systemdescriptor.service.requestreply.CheckSystemStatusReply;
import granite.systemdescriptor.service.requestreply.CheckSystemStatusRequest;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class SystemLoader
{
    private final GraniteHelpServiceClients clients;
    private final Clock                     clock;

    public
    SystemLoader(GraniteHelpServiceClients clients,Clock clock)
    {
        this.clients = clients;
        this.clock   = clock;
    }

    public CompletionStage<SystemOutput>
    load(Set<String> callerAuthorities,List<String> failures)
    {
        CompletionStage<CheckSystemStatusReply> stage;

        try
        {
            stage = clients.getSystemDescriptorQueryClient().checkSystemStatus(new CheckSystemStatusRequest());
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
                        List<String> messages = new ArrayList<>(failures);
                        SystemOutput output   =
                            new SystemOutput()
                                .setCanRediscover(canRediscover(callerAuthorities))
                                .setCanTailPodLogs(canRediscover(callerAuthorities))
                                .setGenerated(clock.instant().toString());

                        if (error != null)
                            messages.add(failure(error.getMessage()));
                        else if (reply == null || !reply.isSuccess())
                            messages.add(failure(reply == null ? null : reply.getFailureMessage()));
                        else
                            output.setDescriptor(reply.getDescriptor()).setStatus(reply.getStatus());

                        return output.setFailureMessages(messages);
                    });
    }

    public boolean
    canRediscover(Set<String> callerAuthorities)
    {
        return callerAuthorities != null && callerAuthorities.contains(ApplicationRolesManager.ADMIN);
    }

    private String
    failure(String message)
    {
        return "Unable to check the system: " + (message == null || message.isBlank() ? "unknown error" : message);
    }
}

//////////////////////////////////////////////////////////////////////////////
