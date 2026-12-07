//////////////////////////////////////////////////////////////////////////////
// SelectSubViewViewTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.session;

import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.SessionInput;
import granite.frontendcontroller.service.requestreply.SessionOutput;
import granite.session.client.requestreply.ISessionCommandServiceClient;
import granite.session.service.requestreply.MergeSessionValuesReply;
import granite.session.service.requestreply.MergeSessionValuesRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("CommitStage")
public
class SelectSubViewViewTest
{
    private ISessionCommandServiceClient commandClient;

    @BeforeEach
    public void
    setUp()
    {
        commandClient = Mockito.mock(ISessionCommandServiceClient.class);
    }

    @Test
    public void
    noCallerIsRefusedWithoutCallingSession()
        throws Exception
    {
        SessionOutput output = run(SessionTestSupport.context("d",null,null),"home","metrics");

        assertEquals("FAILED",output.getStatus());
        assertEquals(List.of("not authenticated"),output.getFailureMessages());
        Mockito.verifyNoInteractions(commandClient);
    }

    @Test
    public void
    invalidNamesAreRefusedWithoutCallingSession()
        throws Exception
    {
        for (String[] pair : List.of(
                 new String[] {"Home","metrics"},
                 new String[] {"home","Metrics"},
                 new String[] {"home.x","metrics"},
                 new String[] {"home","<b>"},
                 new String[] {null,"metrics"},
                 new String[] {"home",null},
                 new String[] {"home","a".repeat(33)}))
        {
            SessionOutput output = run(SessionTestSupport.context("d",11L,7L),pair[0],pair[1]);

            assertEquals(List.of("invalid sub-view"),output.getFailureMessages());
        }

        Mockito.verifyNoInteractions(commandClient);
    }

    @Test
    public void
    selectionIsMergedIntoTheCallerSession()
        throws Exception
    {
        Mockito
            .when(commandClient.mergeSessionValues(Mockito.any(MergeSessionValuesRequest.class)))
            .thenReturn(CompletableFuture.completedFuture(new MergeSessionValuesReply().setSuccess(true)));

        SessionOutput output = run(SessionTestSupport.context("d",11L,7L),"help","chat");

        ArgumentCaptor<MergeSessionValuesRequest> captor = ArgumentCaptor.forClass(MergeSessionValuesRequest.class);

        Mockito.verify(commandClient).mergeSessionValues(captor.capture());
        assertEquals(11L,captor.getValue().getSessionId());
        assertEquals(Map.of("granite.subView.help","chat"),captor.getValue().getValues());
        assertEquals("SELECTED",output.getStatus());
        assertEquals(Map.of("help","chat"),output.getSubViews());
        assertEquals("SessionView",output.getDestination());
    }

    @Test
    public void
    sessionFailureIsRelayed()
        throws Exception
    {
        Mockito
            .when(commandClient.mergeSessionValues(Mockito.any(MergeSessionValuesRequest.class)))
            .thenReturn(CompletableFuture.completedFuture(new MergeSessionValuesReply().setSuccess(false).setFailureMessage("invalid session")));

        assertEquals(List.of("invalid session"),run(SessionTestSupport.context("d",11L,7L),"home","metrics").getFailureMessages());
    }

    @Test
    public void
    exceptionBecomesAGenericFailure()
        throws Exception
    {
        Mockito
            .when(commandClient.mergeSessionValues(Mockito.any(MergeSessionValuesRequest.class)))
            .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("boom")));

        assertEquals(List.of("Unable to save the sub-view"),run(SessionTestSupport.context("d",11L,7L),"home","metrics").getFailureMessages());
    }

    private SessionOutput
    run(SessionRequestContext context,String view,String value)
        throws Exception
    {
        return
            new SelectSubViewView(commandClient,context)
                .apply(
                    new SessionInput()
                        .setSubView(view)
                        .setSubViewValue(value)
                        .setSource("Session.Current")
                        .setCommand("SelectSubView")
                        .setDestination("SessionView"))
                .toCompletableFuture()
                .get();
    }
}

//////////////////////////////////////////////////////////////////////////////
