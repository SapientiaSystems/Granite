//////////////////////////////////////////////////////////////////////////////
// IPendingLoginRepository.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.domain;

import strata.server.core.repository.IRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public
interface IPendingLoginRepository
    extends IRepository<Long,PendingLogin>
{
    Optional<PendingLogin>
    findByHashedTransactionId(String hash);

    List<PendingLogin>
    findByUserId(Long userId);

    List<PendingLogin>
    findExpiredBefore(Instant time);
}

//////////////////////////////////////////////////////////////////////////////
