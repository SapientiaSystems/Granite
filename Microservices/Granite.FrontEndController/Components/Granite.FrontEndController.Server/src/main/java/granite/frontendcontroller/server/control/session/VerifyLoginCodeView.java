//////////////////////////////////////////////////////////////////////////////
// VerifyLoginCodeView.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.session;

import granite.frontendcontroller.server.control.IInputAction;
import granite.frontendcontroller.server.platform.SessionCookies;
import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.SessionInput;
import granite.frontendcontroller.service.requestreply.SessionOutput;
import granite.session.client.requestreply.ISessionCommandServiceClient;
import granite.session.service.requestreply.LoginReply;
import granite.session.service.requestreply.SessionData;
import granite.session.service.requestreply.VerifyLoginCodeRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class VerifyLoginCodeView
    implements IInputAction<SessionInput,SessionOutput>
{
    public static final String CODE_REQUIRED  = "CODE_REQUIRED";
    public static final String INCORRECT_CODE = "incorrect code";
    public static final String NOT_SET_UP     = "Two-factor authentication is not set up for this account";

    private final ISessionCommandServiceClient commandClient;
    private final SessionRequestContext        context;
    private final SessionLoginSettings         settings;
    private final SessionCookies               cookies;

    public
    VerifyLoginCodeView(
        ISessionCommandServiceClient commandClient,
        SessionRequestContext        context,
        SessionLoginSettings         settings,
        SessionCookies               cookies)
    {
        this.commandClient = commandClient;
        this.context       = context;
        this.settings      = settings;
        this.cookies       = cookies;
    }

    @Override
    public CompletionStage<SessionOutput>
    apply(SessionInput input)
    {
        Optional<String> deviceId      = context.getCookie(cookies.getDeviceName()).filter(id -> !id.isBlank());
        Optional<String> transactionId = context.getCookie(cookies.getPendingName()).filter(id -> !id.isBlank());

        if (!settings.isPasswordEnabled() || deviceId.isEmpty() || transactionId.isEmpty())
            return CompletableFuture.completedFuture(refused(input));

        if (input.getLoginCode() == null || input.getLoginCode().isBlank())
            return CompletableFuture.completedFuture(incorrect(input));

        return
            commandClient
                .verifyLoginCode(
                    new VerifyLoginCodeRequest()
                        .setTransactionId(transactionId.get())
                        .setCode(input.getLoginCode().trim())
                        .setDeviceId(deviceId.get()))
                .thenApply(reply -> toOutput(input,reply))
                .exceptionally(e -> refused(input));
    }

    protected SessionOutput
    toOutput(SessionInput input,LoginReply reply)
    {
        if (!reply.isSuccess() && reply.isCodeRequired())
            return incorrect(input);

        SessionData data   = reply.getSessionData();
        String      handle = reply.getSessionHandle();

        if (!reply.isSuccess() || data == null || handle == null || handle.isBlank())
            return refused(input);

        context.addSetCookie(cookies.clearPending());
        context.addSetCookie(cookies.issue(handle,data.getExpires(),Instant.now()));

        return
            describe(input)
                .setUserName(input.getUserName())
                .setAuthorities(data.getAuthorities() == null ? Set.of() : data.getAuthorities())
                .setStatus("AUTHENTICATED");
    }

    private SessionOutput
    incorrect(SessionInput input)
    {
        return
            describe(input)
                .setStatus(CODE_REQUIRED)
                .setFailureMessages(List.of(INCORRECT_CODE));
    }

    private SessionOutput
    refused(SessionInput input)
    {
        context.addSetCookie(cookies.clearPending());
        return describe(input).setStatus("UNAUTHENTICATED");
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
