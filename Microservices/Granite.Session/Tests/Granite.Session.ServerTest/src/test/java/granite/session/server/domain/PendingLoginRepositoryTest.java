//////////////////////////////////////////////////////////////////////////////
// PendingLoginRepositoryTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.domain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import strata.server.spring.inject.RequestAttributeMap;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfiguration.class})
public
class PendingLoginRepositoryTest
{
    private static final AtomicLong USER_IDS = new AtomicLong(81000L);

    @Autowired
    private IPendingLoginRepository target;

    @Autowired
    private ISpringUnitOfWorkManager unitOfWorkManager;

    private TransactionTemplate transaction;

    @BeforeEach
    public void
    setUp()
    {
        RequestContextHolder.setRequestAttributes(new RequestAttributeMap());
        transaction = new TransactionTemplate(unitOfWorkManager);
    }

    @AfterEach
    public void
    tearDown()
    {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void
    savedPendingLoginIsFoundByHashWithAllFields()
    {
        String  hash    = hash();
        Long    userId  = USER_IDS.incrementAndGet();
        Instant expires = Instant.parse("2026-11-29T12:05:00Z");

        transaction.executeWithoutResult(status -> target.save(newPendingLogin(hash,userId,expires)));

        PendingLogin found =
            transaction
                .execute(status -> target.findByHashedTransactionId(hash))
                .orElseThrow();

        assertNotNull(found.getPrimaryId());
        assertNotNull(found.getVersion());
        assertEquals(userId,found.getUserId());
        assertEquals("device-1",found.getDeviceId());
        assertEquals("client",found.getApplication());
        assertEquals("EMAIL",found.getMethod());
        assertEquals("c".repeat(64),found.getCodeHash());
        assertEquals(0,found.getAttempts());
        assertEquals(expires,found.getExpires());
    }

    @Test
    public void
    attemptsArePersisted()
    {
        String hash   = hash();
        Long   userId = USER_IDS.incrementAndGet();

        transaction.executeWithoutResult(status -> target.save(newPendingLogin(hash,userId,Instant.now().plusSeconds(300))));
        transaction.executeWithoutResult(
            status -> target.save(target.findByHashedTransactionId(hash).orElseThrow().incrementAttempts()));

        Integer attempts =
            transaction.execute(status -> target.findByHashedTransactionId(hash).orElseThrow().getAttempts());

        assertEquals(Integer.valueOf(1),attempts);
    }

    @Test
    public void
    findByUserIdReturnsOnlyThatUsersRows()
    {
        Long userId = USER_IDS.incrementAndGet();
        Long other  = USER_IDS.incrementAndGet();

        transaction.executeWithoutResult(
            status ->
            {
                target.save(newPendingLogin(hash(),userId,Instant.now().plusSeconds(300)));
                target.save(newPendingLogin(hash(),other,Instant.now().plusSeconds(300)));
            });

        List<PendingLogin> found = transaction.execute(status -> target.findByUserId(userId));

        assertEquals(1,found.size());
        assertEquals(userId,found.get(0).getUserId());
    }

    @Test
    public void
    findExpiredBeforeReturnsOnlyExpired()
    {
        String  expired = hash();
        String  live    = hash();
        Instant cutoff  = Instant.parse("2030-01-01T00:00:00Z");

        transaction.executeWithoutResult(
            status ->
            {
                target.save(newPendingLogin(expired,USER_IDS.incrementAndGet(),cutoff.minusSeconds(1)));
                target.save(newPendingLogin(live,USER_IDS.incrementAndGet(),cutoff.plusSeconds(300)));
            });

        List<String> hashes =
            transaction
                .execute(status -> target.findExpiredBefore(cutoff))
                .stream()
                .map(PendingLogin::getHashedTransactionId)
                .toList();

        assertTrue(hashes.contains(expired));
        assertFalse(hashes.contains(live));
    }

    @Test
    public void
    duplicateHashIsRejected()
    {
        String hash = hash();

        transaction.executeWithoutResult(
            status -> target.save(newPendingLogin(hash,USER_IDS.incrementAndGet(),Instant.now().plusSeconds(300))));

        assertThrows(
            RuntimeException.class,
            () ->
                transaction.executeWithoutResult(
                    status -> target.save(newPendingLogin(hash,USER_IDS.incrementAndGet(),Instant.now().plusSeconds(300)))));
    }

    @Test
    public void
    toStringHidesHashes()
    {
        PendingLogin pending = newPendingLogin("a".repeat(64),1L,Instant.now());

        assertFalse(pending.toString().contains("a".repeat(64)));
        assertFalse(pending.toString().contains("c".repeat(64)));
    }

    private PendingLogin
    newPendingLogin(String hash,Long userId,Instant expires)
    {
        return
            new PendingLogin()
                .setHashedTransactionId(hash)
                .setUserId(userId)
                .setDeviceId("device-1")
                .setApplication("client")
                .setMethod("EMAIL")
                .setCodeHash("c".repeat(64))
                .setAttempts(0)
                .setExpires(expires);
    }

    private String
    hash()
    {
        return (UUID.randomUUID().toString() + UUID.randomUUID()).replace("-","").substring(0,64);
    }
}

//////////////////////////////////////////////////////////////////////////////
