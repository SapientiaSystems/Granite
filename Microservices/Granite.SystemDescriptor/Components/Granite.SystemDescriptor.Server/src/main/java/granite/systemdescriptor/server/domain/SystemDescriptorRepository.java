//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorRepository.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import strata.server.core.repository.AbstractRepository;
import strata.server.core.unitofwork.IUnitOfWork;

import java.util.Map;
import java.util.Optional;

public
class SystemDescriptorRepository
    extends AbstractRepository<Long,SystemDescriptor>
    implements ISystemDescriptorRepository
{
    public
    SystemDescriptorRepository(IUnitOfWork uow)
    {
        super(SystemDescriptor.class,"primaryId",uow);
        getUnitOfWork()
            .registerQuery(
                "findSystemDescriptorBySystemKey",
                "select e from SystemDescriptor e where e.systemKey = :systemKey");
    }

    @Override
    public Optional<SystemDescriptor>
    findBySystemKey(String systemKey)
    {
        return
            getUnitOfWork()
                .findManyByQuery(
                    SystemDescriptor.class,
                    "findSystemDescriptorBySystemKey",
                    Map.of("systemKey",systemKey))
                .stream()
                .findFirst();
    }
}

//////////////////////////////////////////////////////////////////////////////
