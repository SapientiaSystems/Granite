//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorQueryServiceTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.service.requestreply.GetPodLogReply;
import granite.systemdescriptor.service.requestreply.GetPodLogRequest;
import granite.systemdescriptor.service.requestreply.PodLogData;
import granite.systemdescriptor.service.requestreply.PodLogLineData;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class SystemDescriptorQueryServiceTest
{
    private final List<String> calls = new ArrayList<>();

    @Test
    public void
    testReadsThePodLog()
    {
        SystemDescriptorQueryService service = service();
        GetPodLogReply               reply   =
            service
                .getPodLog(new GetPodLogRequest().setPod("granite-help-queryhost-1").setContainer("main").setPrevious(true).setSinceTime("2026-12-06T22:41:03Z").setTailLines(200))
                .toCompletableFuture()
                .join();

        assertTrue(reply.isSuccess());
        assertEquals(List.of("granite-help-queryhost-1|main|true|2026-12-06T22:41:03Z|200"),calls);
        assertEquals("hello",reply.getLog().getLines().get(0).getText());
    }

    @Test
    public void
    testReportsAFailure()
    {
        GetPodLogReply reply = service().getPodLog(new GetPodLogRequest().setPod("unknown")).toCompletableFuture().join();

        assertFalse(reply.isSuccess());
        assertEquals("Unable to read the pod log: Pod unknown is not part of the system",reply.getFailureMessage());
    }

    private SystemDescriptorQueryService
    service()
    {
        IPodLogReader reader =
            (pod,container,previous,since,tail) ->
            {
                if (pod.equals("unknown"))
                    throw new IllegalArgumentException("Pod unknown is not part of the system");

                calls.add(pod + "|" + container + "|" + previous + "|" + since + "|" + tail);
                return new PodLogData().setPod(pod).setLines(List.of(new PodLogLineData().setText("hello")));
            };

        return new SystemDescriptorQueryService(null,null,null,reader,null);
    }
}

//////////////////////////////////////////////////////////////////////////////
