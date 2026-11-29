//////////////////////////////////////////////////////////////////////////////
// PendingLoginRepository.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.domain;

import strata.server.core.repository.AbstractRepository;
import strata.server.core.unitofwork.IUnitOfWork;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public
class PendingLoginRepository
    extends AbstractRepository<Long,PendingLogin>
    implements IPendingLoginRepository
{
    public
    PendingLoginRepository(IUnitOfWork uow)
    {
        super(PendingLogin.class,"primaryId",uow);
        getUnitOfWork()
            .registerQuery(
                "findPendingLoginByHash",
                "select e from PendingLogin e where e.hashedTransactionId = :hash")
            .registerQuery(
                "findPendingLoginsByUserId",
                "select e from PendingLogin e where e.userId = :userId")
            .registerQuery(
                "findPendingLoginsExpiredBefore",
                "select e from PendingLogin e where e.expires < :time order by e.expires");
    }

    @Override
    public Optional<PendingLogin>
    findByHashedTransactionId(String hash)
    {
        return
            getUnitOfWork()
                .findOneByQuery(
                    PendingLogin.class,
                    "findPendingLoginByHash",
                    Map.of("hash",hash));
    }

    @Override
    public List<PendingLogin>
    findByUserId(Long userId)
    {
        return
            getUnitOfWork()
                .findManyByQuery(
                    PendingLogin.class,
                    "findPendingLoginsByUserId",
                    Map.of("userId",userId))
                .stream()
                .collect(Collectors.toList());
    }

    @Override
    public List<PendingLogin>
    findExpiredBefore(Instant time)
    {
        return
            getUnitOfWork()
                .findManyByQuery(
                    PendingLogin.class,
                    "findPendingLoginsExpiredBefore",
                    Map.of("time",time))
                .stream()
                .collect(Collectors.toList());
    }
}

//////////////////////////////////////////////////////////////////////////////
