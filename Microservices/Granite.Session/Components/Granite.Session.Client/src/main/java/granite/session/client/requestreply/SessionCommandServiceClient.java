//////////////////////////////////////////////////////////////////////////////
// SessionCommandServiceClient.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.client.requestreply;

import granite.session.service.requestreply.*;
import jakarta.ws.rs.client.ClientBuilder;
import strata.client.core.service.CountedClient;
import strata.client.core.service.StandardResponseProcessor;
import strata.client.resteasy.service.RestEasyRestClient;
import strata.foundation.core.utility.BasicRetryExecutor;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;

public
class SessionCommandServiceClient
    extends RestEasyRestClient
    implements ISessionCommandServiceClient
{
    public
    SessionCommandServiceClient(ClientBuilder builder, String baseUrl)
    {
        super(
            builder,
            preprocessBaseUrl(baseUrl),
            "session-command-service/");
    }

    public
    SessionCommandServiceClient(CountedClient client, String baseUrl)
    {
        super(
            client,
            preprocessBaseUrl(baseUrl),
            "session-command-service/");
    }

    public
    SessionCommandServiceClient(CountedClient client, ExecutorService executor, String baseUrl)
    {
        super(
            client,
            executor,
            false,
            preprocessBaseUrl(baseUrl),
            "session-command-service/",
            new StandardResponseProcessor(),
            new BasicRetryExecutor());
    }

    @Override
    public CompletionStage<LoginReply>
    login(LoginRequest request)
    {
        return
            doPostAsync(
                "login",
                LoginReply.class,
                request);
    }

    @Override
    public CompletionStage<StartOktaLoginReply>
    startOktaLogin(StartOktaLoginRequest request)
    {
        return
            doPostAsync(
                "start-okta-login",
                StartOktaLoginReply.class,
                request);
    }

    @Override
    public CompletionStage<CompleteOktaLoginReply>
    completeOktaLogin(CompleteOktaLoginRequest request)
    {
        return
            doPostAsync(
                "complete-okta-login",
                CompleteOktaLoginReply.class,
                request);
    }

    @Override
    public CompletionStage<LoginReply>
    verifyLoginCode(VerifyLoginCodeRequest request)
    {
        return
            doPostAsync(
                "verify-login-code",
                LoginReply.class,
                request);
    }

    @Override
    public CompletionStage<LogoutReply>
    logout(LogoutRequest request)
    {
        return
            doPostAsync(
                "logout",
                LogoutReply.class,
                request);
    }

    @Override
    public CompletionStage<LogoutAllForUserReply>
    logoutAllForUser(LogoutAllForUserRequest request)
    {
        return
            doPostAsync(
                "logout-all-for-user",
                LogoutAllForUserReply.class,
                request);
    }

    @Override
    public CompletionStage<CloseSessionsReply>
    closeSessions(CloseSessionsRequest request)
    {
        return
            doPostAsync(
                "close-sessions",
                CloseSessionsReply.class,
                request);
    }

    @Override
    public CompletionStage<ChangePasswordReply>
    changePassword(ChangePasswordRequest request)
    {
        return
            doPostAsync(
                "change-password",
                ChangePasswordReply.class,
                request);
    }

    @Override
    public CompletionStage<MergeSessionValuesReply>
    mergeSessionValues(MergeSessionValuesRequest request)
    {
        return
            doPostAsync(
                "merge-session-values",
                MergeSessionValuesReply.class,
                request);
    }

    @Override
    public CompletionStage<RefreshReply>
    refresh(RefreshRequest request)
    {
        return
            doPostAsync(
                "refresh",
                RefreshReply.class,
                request);
    }

    @Override
    public CompletionStage<ResolveSessionReply>
    resolveSession(ResolveSessionRequest request)
    {
        return
            doPostAsync(
                "resolve-session",
                ResolveSessionReply.class,
                request);
    }

    @Override
    public CompletionStage<IssueServiceTokenReply>
    issueServiceToken(IssueServiceTokenRequest request)
    {
        return
            doPostAsync(
                "issue-service-token",
                IssueServiceTokenReply.class,
                request);
    }

    @Override
    public CompletionStage<IssueDelegatedTokenReply>
    issueDelegatedToken(IssueDelegatedTokenRequest request)
    {
        return
            doPostAsync(
                "issue-delegated-token",
                IssueDelegatedTokenReply.class,
                request);
    }

    @Override
    public SessionCommandServiceClient
    setAuthorizationHeader(String accessToken)
    {
        setHeader("Authorization","Bearer " + accessToken);
        return this;
    }

    private static String
    preprocessBaseUrl(String baseUrl)
    {
        return
            baseUrl.endsWith("/")
                ? baseUrl
                : baseUrl + '/';
    }

}

//////////////////////////////////////////////////////////////////////////////
