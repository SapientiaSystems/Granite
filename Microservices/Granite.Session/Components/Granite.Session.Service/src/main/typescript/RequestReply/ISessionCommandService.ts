import {ICompletionStage} from "strata.foundation.core/Concurrent";
import {LoginRequest} from "./LoginRequest";
import {LoginReply} from "./LoginReply";
import {StartOktaLoginRequest} from "./StartOktaLoginRequest";
import {StartOktaLoginReply} from "./StartOktaLoginReply";
import {CompleteOktaLoginRequest} from "./CompleteOktaLoginRequest";
import {CompleteOktaLoginReply} from "./CompleteOktaLoginReply";
import {VerifyLoginCodeRequest} from "./VerifyLoginCodeRequest";
import {LogoutRequest} from "./LogoutRequest";
import {LogoutReply} from "./LogoutReply";
import {LogoutAllForUserRequest} from "./LogoutAllForUserRequest";
import {LogoutAllForUserReply} from "./LogoutAllForUserReply";
import {CloseSessionsRequest} from "./CloseSessionsRequest";
import {CloseSessionsReply} from "./CloseSessionsReply";
import {ChangePasswordRequest} from "./ChangePasswordRequest";
import {ChangePasswordReply} from "./ChangePasswordReply";
import {MergeSessionValuesRequest} from "./MergeSessionValuesRequest";
import {MergeSessionValuesReply} from "./MergeSessionValuesReply";
import {RefreshRequest} from "./RefreshRequest";
import {RefreshReply} from "./RefreshReply";
import {ResolveSessionRequest} from "./ResolveSessionRequest";
import {ResolveSessionReply} from "./ResolveSessionReply";
import {IssueServiceTokenRequest} from "./IssueServiceTokenRequest";
import {IssueServiceTokenReply} from "./IssueServiceTokenReply";
import {IssueDelegatedTokenRequest} from "./IssueDelegatedTokenRequest";
import {IssueDelegatedTokenReply} from "./IssueDelegatedTokenReply";

export
interface ISessionCommandService
{
    login(request: LoginRequest):
        ICompletionStage<LoginReply>;

    startOktaLogin(request: StartOktaLoginRequest):
        ICompletionStage<StartOktaLoginReply>;

    completeOktaLogin(request: CompleteOktaLoginRequest):
        ICompletionStage<CompleteOktaLoginReply>;

    verifyLoginCode(request: VerifyLoginCodeRequest):
        ICompletionStage<LoginReply>;

    logout(request: LogoutRequest):
        ICompletionStage<LogoutReply>;

    logoutAllForUser(request: LogoutAllForUserRequest):
        ICompletionStage<LogoutAllForUserReply>;

    closeSessions(request: CloseSessionsRequest):
        ICompletionStage<CloseSessionsReply>;

    changePassword(request: ChangePasswordRequest):
        ICompletionStage<ChangePasswordReply>;

    mergeSessionValues(request: MergeSessionValuesRequest):
        ICompletionStage<MergeSessionValuesReply>;

    refresh(request: RefreshRequest):
        ICompletionStage<RefreshReply>;

    resolveSession(request: ResolveSessionRequest):
        ICompletionStage<ResolveSessionReply>;

    issueServiceToken(request: IssueServiceTokenRequest):
        ICompletionStage<IssueServiceTokenReply>;

    issueDelegatedToken(request: IssueDelegatedTokenRequest):
        ICompletionStage<IssueDelegatedTokenReply>;
}
