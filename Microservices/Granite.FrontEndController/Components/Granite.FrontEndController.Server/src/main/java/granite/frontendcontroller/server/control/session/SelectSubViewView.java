//////////////////////////////////////////////////////////////////////////////
// SelectSubViewView.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.session;

import granite.frontendcontroller.server.control.IInputAction;
import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.SessionInput;
import granite.frontendcontroller.service.requestreply.SessionOutput;
import granite.session.client.requestreply.ISessionCommandServiceClient;
import granite.session.service.requestreply.MergeSessionValuesReply;
import granite.session.service.requestreply.MergeSessionValuesRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.regex.Pattern;

public
class SelectSubViewView
    implements IInputAction<SessionInput,SessionOutput>
{
    public static final String  SUB_VIEW_PREFIX   = "granite.subView.";
    public static final String  NOT_AUTHENTICATED = "not authenticated";
    public static final String  INVALID_SUB_VIEW  = "invalid sub-view";
    public static final String  NOT_SAVED         = "Unable to save the sub-view";

    private static final Pattern VIEW_NAME  = Pattern.compile("[a-z][a-zA-Z0-9]{0,31}");
    private static final Pattern VIEW_VALUE = Pattern.compile("[a-z][a-zA-Z0-9-]{0,31}");

    private final ISessionCommandServiceClient commandClient;
    private final SessionRequestContext        context;

    public
    SelectSubViewView(ISessionCommandServiceClient commandClient,SessionRequestContext context)
    {
        this.commandClient = commandClient;
        this.context = context;
    }

    public static Map<String,String>
    subViewsOf(Map<String,Object> values)
    {
        Map<String,String> subViews = new LinkedHashMap<>();

        if (values == null)
            return subViews;

        values.forEach(
            (key,value) ->
            {
                if (key == null || !key.startsWith(SUB_VIEW_PREFIX) || !(value instanceof String text))
                    return;

                String view = key.substring(SUB_VIEW_PREFIX.length());

                if (VIEW_NAME.matcher(view).matches() && VIEW_VALUE.matcher(text).matches())
                    subViews.put(view,text);
            });
        return subViews;
    }

    @Override
    public CompletionStage<SessionOutput>
    apply(SessionInput input)
    {
        Optional<Long> sessionId = context.getSessionId();

        if (sessionId.isEmpty())
            return CompletableFuture.completedFuture(failed(input,NOT_AUTHENTICATED));

        String view  = input.getSubView();
        String value = input.getSubViewValue();

        if (view == null || value == null || !VIEW_NAME.matcher(view).matches() || !VIEW_VALUE.matcher(value).matches())
            return CompletableFuture.completedFuture(failed(input,INVALID_SUB_VIEW));

        Map<String,Object> values = new LinkedHashMap<>();

        values.put(SUB_VIEW_PREFIX + view,value);
        return
            commandClient
                .mergeSessionValues(
                    new MergeSessionValuesRequest()
                        .setSessionId(sessionId.get())
                        .setValues(values))
                .thenApply(reply -> toOutput(input,reply))
                .exceptionally(e -> failed(input,NOT_SAVED));
    }

    protected SessionOutput
    toOutput(SessionInput input,MergeSessionValuesReply reply)
    {
        if (reply.isSuccess())
            return describe(input).setStatus("SELECTED").setSubViews(new LinkedHashMap<>(Map.of(input.getSubView(),input.getSubViewValue())));

        String message = reply.getFailureMessage();

        return failed(input,message == null || message.isBlank() ? NOT_SAVED : message);
    }

    private SessionOutput
    failed(SessionInput input,String message)
    {
        return describe(input).setStatus("FAILED").setFailureMessages(new ArrayList<>(List.of(message)));
    }

    private SessionOutput
    describe(SessionInput input)
    {
        return
            new SessionOutput()
                .setUserId(input.getUserId())
                .setSource(input.getSource())
                .setCommand(input.getCommand())
                .setDestination(input.getDestination().orElse(null));
    }
}

//////////////////////////////////////////////////////////////////////////////
