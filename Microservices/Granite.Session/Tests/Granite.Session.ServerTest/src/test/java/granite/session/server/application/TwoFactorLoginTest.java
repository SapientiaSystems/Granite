//////////////////////////////////////////////////////////////////////////////
// TwoFactorLoginTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import granite.foundation.core.security.TwoFactorSettings;
import granite.session.server.domain.IOktaLoginTransactionRepository;
import granite.session.server.domain.IPendingLoginRepository;
import granite.session.server.domain.ISessionRepository;
import granite.session.server.domain.LoginMethod;
import granite.session.server.domain.PendingLogin;
import granite.session.server.domain.Session;
import granite.session.server.platform.MockSessionEventSender;
import granite.session.service.requestreply.LoginReply;
import granite.session.service.requestreply.LoginRequest;
import granite.session.service.requestreply.SessionLoginMethod;
import granite.session.service.requestreply.VerifyLoginCodeRequest;
import granite.user.client.requestreply.IUserCommandServiceClient;
import granite.user.client.requestreply.IUserQueryServiceClient;
import granite.user.service.requestreply.AuthenticateUserReply;
import granite.user.service.requestreply.AuthenticateUserRequest;
import granite.user.service.requestreply.CredentialKind;
import granite.user.service.requestreply.FindUsersByKeyReply;
import granite.user.service.requestreply.FindUsersByKeyRequest;
import granite.user.service.requestreply.UserData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.modelmapper.ModelMapper;
import strata.foundation.core.value.EmailAddress;
import strata.foundation.core.value.PhoneNumber;
import strata.server.core.notification.IEmailMessage;
import strata.server.core.notification.IEmailMessageSender;
import strata.server.core.notification.ITextMessage;
import strata.server.core.notification.ITextMessageSender;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class TwoFactorLoginTest
{
    private static final Long    EMAIL_USER_ID = 201L;
    private static final Long    TEXT_USER_ID  = 202L;
    private static final Long    NO_CONTACT_ID = 203L;
    private static final Long    GUEST_ID      = 204L;
    private static final String  EMAIL_USER    = "alice";
    private static final String  TEXT_USER     = "bob";
    private static final String  NO_CONTACT    = "carol";
    private static final String  GUEST         = "guest";
    private static final String  PASSWORD      = "correct-horse";
    private static final String  DEVICE_ID     = "device-A";
    private static final String  MINTED_JWT    = "minted.jwt.token";
    private static final Pattern CODE          = Pattern.compile("\\b(\\d{6})\\b");

    private ISessionRepository             repository;
    private IJwtTokenService               jwtTokenService;
    private IUserCommandServiceClient      userCommandServiceClient;
    private IUserQueryServiceClient        userQueryServiceClient;
    private IEmailMessageSender            emailSender;
    private ITextMessageSender             textSender;
    private IPendingLoginRepository        pendingLogins;
    private Map<Long,PendingLogin>         pendingRows;
    private Map<Long,UserData>             users;
    private Clock                          clock;
    private Instant                        now;
    private SessionCommandService          subject;

    @BeforeEach
    public void
    setUp()
    {
        repository               = Mockito.mock(ISessionRepository.class);
        jwtTokenService          = Mockito.mock(IJwtTokenService.class);
        userCommandServiceClient = Mockito.mock(IUserCommandServiceClient.class);
        userQueryServiceClient   = Mockito.mock(IUserQueryServiceClient.class);
        emailSender              = Mockito.mock(IEmailMessageSender.class);
        textSender               = Mockito.mock(ITextMessageSender.class);
        pendingRows              = new ConcurrentHashMap<>();
        users                    = new LinkedHashMap<>();
        now                      = Instant.parse("2026-11-29T12:00:00Z");
        clock                    = Mockito.mock(Clock.class);

        Mockito.when(clock.instant()).thenAnswer(invocation -> now);
        Mockito.when(jwtTokenService.mint(Mockito.any(Session.class))).thenReturn(MINTED_JWT);
        stubSessionSave();
        stubPendingLogins();
        stubUserLookup();

        addUser(EMAIL_USER_ID,EMAIL_USER,Map.of("email","alice@example.com"));
        addUser(TEXT_USER_ID,TEXT_USER,Map.of("twoFactorMethod","TEXT","phone","+15551234567"));
        addUser(NO_CONTACT_ID,NO_CONTACT,Map.of());
        addUser(GUEST_ID,GUEST,Map.of());

        subject = service(new TwoFactorSettings(true,Set.of(GUEST)),List.of());
    }

    @Test
    public void
    loginWithTwoFactorOffIsUnchanged()
    {
        SessionCommandService service = service(TwoFactorSettings.disabled(),List.of());
        LoginReply            reply   = login(service,EMAIL_USER,PASSWORD);

        assertTrue(reply.isSuccess(),reply.getFailureMessage());
        assertFalse(reply.isCodeRequired());
        assertNull(reply.getTransactionId());
        assertEquals(MINTED_JWT,reply.getAccessToken());
        assertNotNull(reply.getSessionData());
        assertTrue(pendingRows.isEmpty());
        Mockito.verifyNoInteractions(emailSender,textSender);
    }

    @Test
    public void
    loginRequiresACodeAndSendsOneEmail()
    {
        LoginReply reply = login(EMAIL_USER,PASSWORD);

        assertTrue(reply.isSuccess(),reply.getFailureMessage());
        assertTrue(reply.isCodeRequired());
        assertNotNull(reply.getTransactionId());
        assertEquals("a•••@example.com",reply.getCodeDestination());
        assertNull(reply.getSessionData());
        assertNull(reply.getAccessToken());
        assertNull(reply.getRefreshToken());
        assertNull(reply.getSessionHandle());
        Mockito.verify(repository,Mockito.never()).save(Mockito.any(Session.class));
        Mockito.verify(jwtTokenService,Mockito.never()).mint(Mockito.any(Session.class));

        IEmailMessage message = sentEmail();
        String        code    = codeIn(message.getContent());

        assertEquals(Set.of(EmailAddress.of("alice@example.com")),message.getRecipients());
        assertEquals(EmailAddress.of(TwoFactorLoginSettings.DEFAULT_EMAIL_FROM),message.getSender());
        assertEquals(TwoFactorLoginSettings.DEFAULT_EMAIL_SUBJECT,message.getSubject());
        assertEquals("Your Granite security code is " + code + ". It expires in 5 minutes.",message.getContent());
        Mockito.verifyNoInteractions(textSender);

        PendingLogin pending = onlyPendingLogin();

        assertEquals(EMAIL_USER_ID,pending.getUserId());
        assertEquals(DEVICE_ID,pending.getDeviceId());
        assertEquals(Session.DEFAULT_APPLICATION,pending.getApplication());
        assertEquals("EMAIL",pending.getMethod());
        assertEquals(0,pending.getAttempts());
        assertEquals(now.plus(Duration.ofMinutes(5)),pending.getExpires());
        assertEquals(new RefreshTokenService().hash(reply.getTransactionId()),pending.getHashedTransactionId());
        assertNotEquals(reply.getTransactionId(),pending.getHashedTransactionId());
        assertFalse(pending.getCodeHash().contains(code));
        assertEquals(64,pending.getCodeHash().length());
        assertFalse(reply.toString().contains(reply.getTransactionId()));
        assertFalse(reply.toString().contains(code));
    }

    @Test
    public void
    textUsersGetOneTextMessage()
    {
        LoginReply reply = login(TEXT_USER,PASSWORD);

        assertTrue(reply.isCodeRequired());
        assertEquals("+••••••4567",reply.getCodeDestination());

        ArgumentCaptor<ITextMessage> captor = ArgumentCaptor.forClass(ITextMessage.class);

        Mockito.verify(textSender,Mockito.times(1)).send(captor.capture());
        Mockito.verifyNoInteractions(emailSender);
        assertEquals(Set.of(PhoneNumber.of("+15551234567")),captor.getValue().getRecipients());
        assertNotNull(codeIn(captor.getValue().getContent()));
        assertEquals("TEXT",onlyPendingLogin().getMethod());
    }

    @Test
    public void
    verifyWithTheCorrectCodeCreatesTheSession()
    {
        LoginReply pending = login(EMAIL_USER,PASSWORD);
        LoginReply reply   = verify(pending.getTransactionId(),codeIn(sentEmail().getContent()),DEVICE_ID);

        assertTrue(reply.isSuccess(),reply.getFailureMessage());
        assertFalse(reply.isCodeRequired());
        assertEquals(MINTED_JWT,reply.getAccessToken());
        assertNotNull(reply.getRefreshToken());
        assertNotNull(reply.getSessionHandle());
        assertNotNull(reply.getSessionData());
        assertEquals(EMAIL_USER_ID,reply.getSessionData().getUserId());
        assertEquals(DEVICE_ID,reply.getSessionData().getDeviceId());
        assertEquals(SessionLoginMethod.PASSWORD,reply.getSessionData().getLoginMethod());
        assertTrue(pendingRows.isEmpty());

        ArgumentCaptor<Session> captor = ArgumentCaptor.forClass(Session.class);

        Mockito.verify(repository,Mockito.atLeastOnce()).save(captor.capture());
        assertEquals(LoginMethod.PASSWORD,captor.getValue().getLoginMethod());
        assertEquals(Set.of("ROLE_USER"),captor.getValue().getAuthorities());
    }

    @Test
    public void
    aCodeIsSingleUse()
    {
        LoginReply pending = login(EMAIL_USER,PASSWORD);
        String     code    = codeIn(sentEmail().getContent());

        assertTrue(verify(pending.getTransactionId(),code,DEVICE_ID).isSuccess());

        LoginReply reused = verify(pending.getTransactionId(),code,DEVICE_ID);

        assertFalse(reused.isSuccess());
        assertFalse(reused.isCodeRequired());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,reused.getFailureMessage());
        assertNull(reused.getAccessToken());
    }

    @Test
    public void
    aWrongCodeCountsAnAttemptUntilTheLimit()
    {
        LoginReply pending = login(EMAIL_USER,PASSWORD);
        String     code    = codeIn(sentEmail().getContent());
        String     wrong   = wrongCode(code);

        for (int attempt = 1; attempt < TwoFactorLoginSettings.DEFAULT_MAX_ATTEMPTS; attempt++)
        {
            LoginReply reply = verify(pending.getTransactionId(),wrong,DEVICE_ID);

            assertFalse(reply.isSuccess());
            assertTrue(reply.isCodeRequired());
            assertEquals(SessionCommandService.INCORRECT_CODE,reply.getFailureMessage());
            assertEquals(attempt,onlyPendingLogin().getAttempts());
        }

        LoginReply last = verify(pending.getTransactionId(),wrong,DEVICE_ID);

        assertFalse(last.isSuccess());
        assertFalse(last.isCodeRequired());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,last.getFailureMessage());
        assertTrue(pendingRows.isEmpty());

        LoginReply late = verify(pending.getTransactionId(),code,DEVICE_ID);

        assertFalse(late.isSuccess());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,late.getFailureMessage());
        Mockito.verify(repository,Mockito.never()).save(Mockito.any(Session.class));
    }

    @Test
    public void
    anExpiredCodeIsRefused()
    {
        LoginReply pending = login(EMAIL_USER,PASSWORD);
        String     code    = codeIn(sentEmail().getContent());

        now = now.plus(Duration.ofMinutes(5));

        LoginReply reply = verify(pending.getTransactionId(),code,DEVICE_ID);

        assertFalse(reply.isSuccess());
        assertFalse(reply.isCodeRequired());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,reply.getFailureMessage());
        assertTrue(pendingRows.isEmpty());
    }

    @Test
    public void
    anotherDeviceIsRefused()
    {
        LoginReply pending = login(EMAIL_USER,PASSWORD);
        LoginReply reply   = verify(pending.getTransactionId(),codeIn(sentEmail().getContent()),"device-B");

        assertFalse(reply.isSuccess());
        assertFalse(reply.isCodeRequired());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,reply.getFailureMessage());
        assertTrue(pendingRows.isEmpty());
    }

    @Test
    public void
    unknownOrBlankInputIsRefused()
    {
        login(EMAIL_USER,PASSWORD);

        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,verify("unknown-transaction","123456",DEVICE_ID).getFailureMessage());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,verify("","123456",DEVICE_ID).getFailureMessage());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,verify(null,"123456",DEVICE_ID).getFailureMessage());
        assertEquals(0,onlyPendingLogin().getAttempts());
    }

    @Test
    public void
    aMissingContactIsReportedAfterThePassword()
    {
        LoginReply reply = login(NO_CONTACT,PASSWORD);

        assertFalse(reply.isSuccess());
        assertFalse(reply.isCodeRequired());
        assertEquals(SessionCommandService.TWO_FACTOR_NOT_SET_UP,reply.getFailureMessage());
        assertNull(reply.getTransactionId());
        assertTrue(pendingRows.isEmpty());
        Mockito.verifyNoInteractions(emailSender,textSender);
        Mockito.verify(repository,Mockito.never()).save(Mockito.any(Session.class));
    }

    @Test
    public void
    aSecondLoginReplacesThePendingOne()
    {
        LoginReply first  = login(EMAIL_USER,PASSWORD);
        LoginReply second = login(EMAIL_USER,PASSWORD);

        assertNotEquals(first.getTransactionId(),second.getTransactionId());
        assertEquals(
            new RefreshTokenService().hash(second.getTransactionId()),
            onlyPendingLogin().getHashedTransactionId());

        List<IEmailMessage> sent  = sentEmails(2);
        LoginReply          stale = verify(first.getTransactionId(),codeIn(sent.get(0).getContent()),DEVICE_ID);

        assertFalse(stale.isSuccess());
        assertEquals(SessionCommandService.CODE_EXPIRED_OR_INVALID,stale.getFailureMessage());
        assertTrue(verify(second.getTransactionId(),codeIn(sent.get(1).getContent()),DEVICE_ID).isSuccess());
    }

    @Test
    public void
    anExemptUserWithTheRightPasswordGetsASessionWithoutACode()
    {
        LoginReply reply = login(GUEST,PASSWORD);

        assertTrue(reply.isSuccess(),reply.getFailureMessage());
        assertFalse(reply.isCodeRequired());
        assertEquals(MINTED_JWT,reply.getAccessToken());
        assertNotNull(reply.getSessionData());
        assertTrue(pendingRows.isEmpty());
        Mockito.verifyNoInteractions(emailSender,textSender);
    }

    @Test
    public void
    anExemptUserStillNeedsThePassword()
    {
        LoginReply reply = login(GUEST,"wrong-password");

        assertFalse(reply.isSuccess());
        assertFalse(reply.isCodeRequired());
        assertEquals("invalid credentials",reply.getFailureMessage());
        assertNull(reply.getAccessToken());
        assertTrue(pendingRows.isEmpty());
        Mockito.verifyNoInteractions(emailSender,textSender);
        Mockito.verify(repository,Mockito.never()).save(Mockito.any(Session.class));
    }

    @Test
    public void
    aWrongPasswordNeverSendsACode()
    {
        LoginReply reply = login(EMAIL_USER,"wrong-password");

        assertFalse(reply.isSuccess());
        assertFalse(reply.isCodeRequired());
        assertEquals("invalid credentials",reply.getFailureMessage());
        assertTrue(pendingRows.isEmpty());
        Mockito.verifyNoInteractions(emailSender,textSender);
    }

    @Test
    public void
    verifyReappliesTheLoginGate()
    {
        SessionCommandService gated = service(new TwoFactorSettings(true,Set.of()),List.of("ROLE_USER"));
        LoginReply            first = login(gated,EMAIL_USER,PASSWORD);

        assertTrue(first.isCodeRequired());
        users.put(
            EMAIL_USER_ID,
            new UserData()
                .setUserId(EMAIL_USER_ID)
                .setUserName(EMAIL_USER)
                .setAuthorities(Set.of())
                .setValues(new LinkedHashMap<>(Map.of("email","alice@example.com"))));

        LoginReply reply = verify(gated,first.getTransactionId(),codeIn(sentEmail().getContent()),DEVICE_ID);

        assertFalse(reply.isSuccess());
        assertEquals("invalid credentials",reply.getFailureMessage());
        assertNull(reply.getAccessToken());
        assertTrue(pendingRows.isEmpty());
    }

    @Test
    public void
    accessTokenLoginNeverAsksForACode()
    {
        Session existing =
            new Session()
                .setSessionId(77L)
                .setUserId(EMAIL_USER_ID)
                .setDeviceId(DEVICE_ID)
                .setAccessToken("existing.jwt")
                .setExpires(now.plus(Duration.ofHours(1)));

        Mockito.when(repository.findByAccessToken("existing.jwt")).thenReturn(Optional.of(existing));

        LoginReply reply =
            subject
                .login(
                    new LoginRequest()
                        .setUserName(EMAIL_USER)
                        .setCredential("existing.jwt")
                        .setCredentialKind(CredentialKind.ACCESS_TOKEN)
                        .setDeviceId("device-C"))
                .toCompletableFuture()
                .join();

        assertTrue(reply.isSuccess(),reply.getFailureMessage());
        assertFalse(reply.isCodeRequired());
        Mockito.verifyNoInteractions(emailSender,textSender);
    }

    private SessionCommandService
    service(TwoFactorSettings settings,List<String> requiredAuthorities)
    {
        return
            new SessionCommandService(
                repository,
                Mockito.mock(IOktaLoginTransactionRepository.class),
                jwtTokenService,
                new RefreshTokenService(),
                userCommandServiceClient,
                userQueryServiceClient,
                Mockito.mock(IOktaClient.class),
                new OktaSettings(),
                new PasswordLoginSettings(),
                new ApplicationLoginGate(
                    List.of(Session.DEFAULT_APPLICATION),
                    new RequiredAuthoritiesLoginGate(requiredAuthorities),
                    Map.of()),
                new MockSessionEventSender(),
                new ModelMapper().registerModule(new MappingModule()),
                Duration.ofHours(24),
                Duration.ofMinutes(2),
                clock,
                new GraniteApplicationRolesManagerSupplier().get(),
                null,
                new TwoFactorLogin(
                    pendingLogins,
                    settings,
                    new TwoFactorLoginSettings(),
                    emailSender,
                    textSender));
    }

    private LoginReply
    login(String userName,String password)
    {
        return login(subject,userName,password);
    }

    private LoginReply
    login(SessionCommandService service,String userName,String password)
    {
        return
            service
                .login(
                    new LoginRequest()
                        .setUserName(userName)
                        .setCredential(password)
                        .setCredentialKind(CredentialKind.PASSWORD)
                        .setDeviceId(DEVICE_ID))
                .toCompletableFuture()
                .join();
    }

    private LoginReply
    verify(String transactionId,String code,String deviceId)
    {
        return verify(subject,transactionId,code,deviceId);
    }

    private LoginReply
    verify(SessionCommandService service,String transactionId,String code,String deviceId)
    {
        return
            service
                .verifyLoginCode(
                    new VerifyLoginCodeRequest()
                        .setTransactionId(transactionId)
                        .setCode(code)
                        .setDeviceId(deviceId))
                .toCompletableFuture()
                .join();
    }

    private IEmailMessage
    sentEmail()
    {
        return sentEmails(1).get(0);
    }

    private List<IEmailMessage>
    sentEmails(int count)
    {
        ArgumentCaptor<IEmailMessage> captor = ArgumentCaptor.forClass(IEmailMessage.class);

        Mockito.verify(emailSender,Mockito.times(count)).send(captor.capture());
        return captor.getAllValues();
    }

    private String
    codeIn(String content)
    {
        Matcher matcher = CODE.matcher(content);

        assertTrue(matcher.find(),"the message carries a six-digit code");
        return matcher.group(1);
    }

    private String
    wrongCode(String code)
    {
        return code.equals("000000") ? "000001" : "000000";
    }

    private PendingLogin
    onlyPendingLogin()
    {
        assertEquals(1,pendingRows.size());
        return pendingRows.values().iterator().next();
    }

    private void
    addUser(Long userId,String userName,Map<String,Object> values)
    {
        Map<String,Object> stored = new LinkedHashMap<>(values);

        stored.put(SessionCommandService.ROLES_ASSIGNED,true);
        users.put(
            userId,
            new UserData()
                .setUserId(userId)
                .setUserName(userName)
                .setAuthorities(Set.of("ROLE_USER"))
                .setValues(stored));
    }

    private void
    stubSessionSave()
    {
        AtomicLong next = new AtomicLong(500L);

        Mockito
            .when(repository.save(Mockito.any(Session.class)))
            .thenAnswer(
                invocation ->
                {
                    Session session = invocation.getArgument(0);

                    if (session.getSessionId() == null)
                        session.setSessionId(next.getAndIncrement());

                    return session;
                });
    }

    private void
    stubPendingLogins()
    {
        AtomicLong next = new AtomicLong(900L);

        pendingLogins = Mockito.mock(IPendingLoginRepository.class);
        Mockito
            .when(pendingLogins.save(Mockito.any(PendingLogin.class)))
            .thenAnswer(
                invocation ->
                {
                    PendingLogin pending = invocation.getArgument(0);

                    if (pending.getPrimaryId() == null)
                        pending.setPrimaryId(next.getAndIncrement());

                    pendingRows.put(pending.getPrimaryId(),pending);
                    return pending;
                });
        Mockito
            .doAnswer(
                invocation ->
                {
                    PendingLogin pending = invocation.getArgument(0);

                    pendingRows.remove(pending.getPrimaryId());
                    return null;
                })
            .when(pendingLogins)
            .delete(Mockito.any(PendingLogin.class));
        Mockito
            .when(pendingLogins.findByHashedTransactionId(Mockito.anyString()))
            .thenAnswer(
                invocation ->
                {
                    String hash = invocation.getArgument(0);

                    for (PendingLogin pending : pendingRows.values())
                        if (hash.equals(pending.getHashedTransactionId()))
                            return Optional.of(pending);

                    return Optional.empty();
                });
        Mockito
            .when(pendingLogins.findByUserId(Mockito.anyLong()))
            .thenAnswer(
                invocation ->
                {
                    Long               userId = invocation.getArgument(0);
                    List<PendingLogin> found  = new ArrayList<>();

                    for (PendingLogin pending : pendingRows.values())
                        if (userId.equals(pending.getUserId()))
                            found.add(pending);

                    return found;
                });
    }

    private void
    stubUserLookup()
    {
        Mockito
            .when(userCommandServiceClient.authenticateUser(Mockito.any(AuthenticateUserRequest.class)))
            .thenAnswer(
                invocation ->
                {
                    AuthenticateUserRequest request = invocation.getArgument(0);
                    UserData                found   = null;

                    for (UserData user : users.values())
                        if (user.getUserName().equals(request.getUserName()))
                            found = user;

                    boolean valid = found != null && PASSWORD.equals(request.getCredential());

                    return
                        CompletableFuture.completedFuture(
                            new AuthenticateUserReply(request)
                                .setSuccess(true)
                                .setValid(valid)
                                .setUser(valid ? found : null));
                });
        Mockito
            .when(userQueryServiceClient.findUsersByKey(Mockito.any(FindUsersByKeyRequest.class)))
            .thenAnswer(
                invocation ->
                    CompletableFuture.completedFuture(
                        new FindUsersByKeyReply(invocation.getArgument(0))
                            .setFoundUsers(List.copyOf(users.values()))
                            .setSuccess(true)));
    }
}

//////////////////////////////////////////////////////////////////////////////
