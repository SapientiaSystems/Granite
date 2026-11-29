//////////////////////////////////////////////////////////////////////////////
// TwoFactorContactEnforcementTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.user.server.application;

import granite.foundation.core.security.GraniteApplicationRolesManagerSupplier;
import granite.foundation.core.security.TwoFactorSettings;
import granite.user.server.domain.IUserRepository;
import granite.user.server.domain.User;
import granite.user.service.event.IUserEventSender;
import granite.user.service.requestreply.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class TwoFactorContactEnforcementTest
{
    private static final Long   USER_ID  = 42L;
    private static final String PASSWORD = "long-enough-password";

    private IUserRepository repository;
    private User            stored;

    @BeforeEach
    public void
    setUp()
    {
        repository = Mockito.mock(IUserRepository.class);
        stored     =
            new User()
                .setPrimaryId(USER_ID)
                .setUserName("alice")
                .setPassword("stored-hash");
        stored.setValue("email","alice@example.com");

        Mockito.when(repository.save(Mockito.any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Mockito.when(repository.findById(USER_ID)).thenReturn(Optional.of(stored));
        Mockito.when(repository.findAllByIdIn(Mockito.anySet())).thenReturn(Map.of(USER_ID,Optional.of(stored)));
    }

    @Test
    public void
    disabledRequiresNoContact()
    {
        assertTrue(create(service(false),new CreateUserData().setUserName("bob").setPassword(PASSWORD)).isSuccess());
    }

    @Test
    public void
    enabledRequiresEmailByDefault()
    {
        CreateUserReply refused = create(service(true),new CreateUserData().setUserName("bob").setPassword(PASSWORD));

        assertFalse(refused.isSuccess());
        assertEquals("email is required for two-factor method EMAIL",refused.getFailureMessage());
        Mockito.verify(repository,Mockito.never()).save(Mockito.any(User.class));

        assertTrue(
            create(
                service(true),
                new CreateUserData()
                    .setUserName("bob")
                    .setPassword(PASSWORD)
                    .setValues(Map.of("email","bob@example.com")))
                .isSuccess());
    }

    @Test
    public void
    textRequiresAPhone()
    {
        CreateUserReply refused =
            create(
                service(true),
                new CreateUserData()
                    .setUserName("bob")
                    .setPassword(PASSWORD)
                    .setValues(Map.of("twoFactorMethod","TEXT","email","bob@example.com")));

        assertFalse(refused.isSuccess());
        assertEquals("phone is required for two-factor method TEXT",refused.getFailureMessage());

        assertTrue(
            create(
                service(true),
                new CreateUserData()
                    .setUserName("bob")
                    .setPassword(PASSWORD)
                    .setValues(Map.of("twoFactorMethod","TEXT","phone","+15551234567")))
                .isSuccess());
    }

    @Test
    public void
    exemptAndPasswordlessUsersNeedNoContact()
    {
        assertTrue(create(service(true),new CreateUserData().setUserName("guest").setPassword(PASSWORD)).isSuccess());
        assertTrue(create(service(true),new CreateUserData().setUserName("okta-user")).isSuccess());
    }

    @Test
    public void
    updateThatRemovesTheContactIsRefusedWithoutChanges()
    {
        UpdateUserReply reply =
            service(true)
                .updateUser(
                    new UpdateUserRequest()
                        .setUserToUpdate(new UpdateUserData().setUserId(USER_ID).setValues(Map.of("team","blue"))))
                .toCompletableFuture()
                .join();

        assertFalse(reply.isSuccess());
        assertEquals("email is required for two-factor method EMAIL",reply.getFailureMessage());
        assertEquals("alice@example.com",stored.getValues().get("email"));
    }

    @Test
    public void
    updateThatKeepsTheContactSucceeds()
    {
        UpdateUserReply reply =
            service(true)
                .updateUser(
                    new UpdateUserRequest()
                        .setUserToUpdate(
                            new UpdateUserData().setUserId(USER_ID).setAuthorities(Set.of("ROLE_USER"))))
                .toCompletableFuture()
                .join();

        assertTrue(reply.isSuccess(),reply.getFailureMessage());
    }

    @Test
    public void
    batchUpdateWithInvalidPhoneIsRefusedWithoutChanges()
    {
        UpdateUsersReply reply =
            service(true)
                .updateUsers(
                    new UpdateUsersRequest()
                        .setUsersToUpdate(
                            List.of(
                                new UpdateUserData()
                                    .setUserId(USER_ID)
                                    .setValues(Map.of("twoFactorMethod","TEXT","phone","555")))))
                .toCompletableFuture()
                .join();

        assertFalse(reply.isSuccess());
        assertEquals("phone must be an E.164 number such as +15551234567",reply.getFailureMessage());
        assertEquals("alice@example.com",stored.getValues().get("email"));
        assertFalse(stored.getValues().containsKey("phone"));
    }

    private UserCommandService
    service(boolean enabled)
    {
        return
            new UserCommandService(
                repository,
                Mockito.mock(IUserEventSender.class),
                new ModelMapper().registerModule(new MappingModule()),
                new BCryptPasswordEncoder(4),
                LoginLockoutPolicy.defaults(),
                new GraniteApplicationRolesManagerSupplier().get(),
                new PasswordPolicy(8,128),
                new TwoFactorSettings(enabled,Set.of("guest")));
    }

    private CreateUserReply
    create(UserCommandService service,CreateUserData data)
    {
        return
            service
                .createUser(new CreateUserRequest().setUserToCreate(data))
                .toCompletableFuture()
                .join();
    }
}

//////////////////////////////////////////////////////////////////////////////
