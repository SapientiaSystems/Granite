//////////////////////////////////////////////////////////////////////////////
// VerifyLoginCodeViewTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.control.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import granite.frontendcontroller.server.platform.SessionRequestContext;
import granite.frontendcontroller.service.requestreply.SessionInput;
import granite.frontendcontroller.service.requestreply.SessionOutput;
import granite.session.client.requestreply.ISessionCommandServiceClient;
import granite.session.service.requestreply.LoginReply;
import granite.session.service.requestreply.LoginRequest;
import granite.session.service.requestreply.SessionData;
import granite.session.service.requestreply.VerifyLoginCodeRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import strata.foundation.core.mapper.ObjectMapperSupplier;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class VerifyLoginCodeViewTest
{
    private static final String TRANSACTION_ID = "pending-transaction-secret";
    private static final String CODE           = "123456";
    private static final String HANDLE         = "session-handle-secret-value";

    private ISessionCommandServiceClient commandClient;

    @BeforeEach
    public void
    setUp()
    {
        commandClient = Mockito.mock(ISessionCommandServiceClient.class);
    }

    @Test
    public void
    passwordLoginThatNeedsACodeSetsThePendingCookieOnly()
        throws Exception
    {
        SessionRequestContext context = context("device-1",null);

        Mockito
            .when(commandClient.login(Mockito.any(LoginRequest.class)))
            .thenReturn(
                CompletableFuture.completedFuture(
                    new LoginReply()
                        .setSuccess(true)
                        .setCodeRequired(true)
                        .setTransactionId(TRANSACTION_ID)
                        .setCodeDestination("a•••@example.com")));

        SessionOutput output =
            new LoginView(commandClient,context,new SessionLoginSettings(true,false),SessionTestSupport.COOKIES)
                .apply(SessionTestSupport.login("alice",SessionTestSupport.PASSWORD))
                .toCompletableFuture()
                .get();

        assertEquals("CODE_REQUIRED",output.getStatus());
        assertEquals("a•••@example.com",output.getCodeDestination());
        assertEquals(1,context.getSetCookies().size());

        String cookie = context.getSetCookies().get(0);

        assertTrue(cookie.startsWith(SessionTestSupport.NAMES.getPending() + "=" + TRANSACTION_ID + ";"));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(cookie.contains("SameSite=Strict"));
        assertFalse(serialize(output).contains(TRANSACTION_ID));
    }

    @Test
    public void
    passwordLoginWithoutContactReportsTheSetupMessage()
        throws Exception
    {
        SessionRequestContext context = context("device-1",null);

        Mockito
            .when(commandClient.login(Mockito.any(LoginRequest.class)))
            .thenReturn(
                CompletableFuture.completedFuture(
                    new LoginReply().setSuccess(false).setFailureMessage(VerifyLoginCodeView.NOT_SET_UP)));

        SessionOutput output =
            new LoginView(commandClient,context,new SessionLoginSettings(true,false),SessionTestSupport.COOKIES)
                .apply(SessionTestSupport.login("alice",SessionTestSupport.PASSWORD))
                .toCompletableFuture()
                .get();

        assertEquals("UNAUTHENTICATED",output.getStatus());
        assertEquals(List.of(VerifyLoginCodeView.NOT_SET_UP),output.getFailureMessages());
        assertTrue(context.getSetCookies().isEmpty());
    }

    @Test
    public void
    correctCodeIssuesTheSessionAndClearsThePendingCookie()
        throws Exception
    {
        SessionRequestContext context = context("device-1",TRANSACTION_ID);

        Mockito
            .when(commandClient.verifyLoginCode(Mockito.any(VerifyLoginCodeRequest.class)))
            .thenReturn(
                CompletableFuture.completedFuture(
                    new LoginReply()
                        .setSuccess(true)
                        .setSessionHandle(HANDLE)
                        .setSessionData(
                            new SessionData()
                                .setSessionId(11L)
                                .setUserId(7L)
                                .setExpires(Instant.now().plusSeconds(3600))
                                .setAuthorities(Set.of("ROLE_ADMIN")))));

        SessionOutput output = run(context," 123456 ");

        ArgumentCaptor<VerifyLoginCodeRequest> captor = ArgumentCaptor.forClass(VerifyLoginCodeRequest.class);

        Mockito.verify(commandClient).verifyLoginCode(captor.capture());
        assertEquals(TRANSACTION_ID,captor.getValue().getTransactionId());
        assertEquals(CODE,captor.getValue().getCode());
        assertEquals("device-1",captor.getValue().getDeviceId());
        assertEquals("AUTHENTICATED",output.getStatus());
        assertEquals(Set.of("ROLE_ADMIN"),output.getAuthorities());

        List<String> cookies = context.getSetCookies();

        assertEquals(2,cookies.size());
        assertPendingCleared(cookies);
        assertTrue(cookies.stream().anyMatch(c -> c.startsWith(SessionTestSupport.NAMES.getSession() + "=" + HANDLE + ";")));

        String json = serialize(output);

        assertFalse(json.contains(HANDLE));
        assertFalse(json.contains(TRANSACTION_ID));
        assertFalse(json.contains(CODE));
    }

    @Test
    public void
    incorrectCodeKeepsThePendingCookieForAnotherTry()
        throws Exception
    {
        SessionRequestContext context = context("device-1",TRANSACTION_ID);

        Mockito
            .when(commandClient.verifyLoginCode(Mockito.any(VerifyLoginCodeRequest.class)))
            .thenReturn(
                CompletableFuture.completedFuture(
                    new LoginReply().setSuccess(false).setCodeRequired(true).setFailureMessage("incorrect code")));

        SessionOutput output = run(context,"000000");

        assertEquals("CODE_REQUIRED",output.getStatus());
        assertEquals(List.of("incorrect code"),output.getFailureMessages());
        assertTrue(context.getSetCookies().isEmpty());
    }

    @Test
    public void
    terminalFailureClearsThePendingCookie()
        throws Exception
    {
        SessionRequestContext context = context("device-1",TRANSACTION_ID);

        Mockito
            .when(commandClient.verifyLoginCode(Mockito.any(VerifyLoginCodeRequest.class)))
            .thenReturn(
                CompletableFuture.completedFuture(
                    new LoginReply().setSuccess(false).setFailureMessage("code expired or invalid")));

        assertEquals("UNAUTHENTICATED",run(context,CODE).getStatus());
        assertEquals(1,context.getSetCookies().size());
        assertPendingCleared(context.getSetCookies());
    }

    @Test
    public void
    sessionErrorClearsThePendingCookie()
        throws Exception
    {
        SessionRequestContext context = context("device-1",TRANSACTION_ID);

        Mockito
            .when(commandClient.verifyLoginCode(Mockito.any(VerifyLoginCodeRequest.class)))
            .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));

        assertEquals("UNAUTHENTICATED",run(context,CODE).getStatus());
        assertPendingCleared(context.getSetCookies());
    }

    @Test
    public void
    missingCookiesAreRefusedWithoutCallingSession()
        throws Exception
    {
        assertEquals("UNAUTHENTICATED",run(context("device-1",null),CODE).getStatus());
        assertEquals("UNAUTHENTICATED",run(context(null,TRANSACTION_ID),CODE).getStatus());
        Mockito.verifyNoInteractions(commandClient);
    }

    @Test
    public void
    blankCodeAsksAgainWithoutCallingSession()
        throws Exception
    {
        SessionOutput output = run(context("device-1",TRANSACTION_ID),"  ");

        assertEquals("CODE_REQUIRED",output.getStatus());
        Mockito.verifyNoInteractions(commandClient);
    }

    @Test
    public void
    loginCodeIsWriteOnlyAndNotInToString()
        throws Exception
    {
        SessionInput input = input(CODE);

        assertFalse(input.toString().contains(CODE));
        assertFalse(serialize(input).contains(CODE));
        assertEquals(
            CODE,
            new ObjectMapperSupplier().get().readValue("{\"loginCode\":\"" + CODE + "\"}",SessionInput.class).getLoginCode());
    }

    private SessionOutput
    run(SessionRequestContext context,String code)
        throws Exception
    {
        return
            new VerifyLoginCodeView(commandClient,context,new SessionLoginSettings(true,false),SessionTestSupport.COOKIES)
                .apply(input(code))
                .toCompletableFuture()
                .get();
    }

    private static SessionInput
    input(String code)
    {
        return
            new SessionInput()
                .setLoginCode(code)
                .setSource("Session.New")
                .setCommand("VerifyLoginCode")
                .setDestination("LoginView");
    }

    private static SessionRequestContext
    context(String deviceId,String transactionId)
    {
        Map<String,String> cookies = new HashMap<>();

        if (deviceId != null)
            cookies.put(SessionTestSupport.NAMES.getDevice(),deviceId);

        if (transactionId != null)
            cookies.put(SessionTestSupport.NAMES.getPending(),transactionId);

        return new SessionRequestContext(cookies,null);
    }

    private static void
    assertPendingCleared(List<String> cookies)
    {
        assertTrue(
            cookies
                .stream()
                .anyMatch(c -> c.startsWith(SessionTestSupport.NAMES.getPending() + "=;") && c.contains("Max-Age=0")));
    }

    private static String
    serialize(Object value)
        throws Exception
    {
        ObjectMapper mapper = new ObjectMapperSupplier().get();

        return mapper.writeValueAsString(value);
    }
}

//////////////////////////////////////////////////////////////////////////////
