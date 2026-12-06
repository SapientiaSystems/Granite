//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorQueryService.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.server.domain.ISystemDescriptorRepository;
import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.requestreply.CheckSystemStatusReply;
import granite.systemdescriptor.service.requestreply.CheckSystemStatusRequest;
import granite.systemdescriptor.service.requestreply.GetSystemDescriptorReply;
import granite.systemdescriptor.service.requestreply.GetSystemDescriptorRequest;
import granite.systemdescriptor.service.requestreply.SystemDescriptorData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.modelmapper.ModelMapper;
import strata.foundation.core.concurrent.CurrentThreadExecutor;
import strata.foundation.core.transfer.ExceptionData;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class SystemDescriptorQueryService
    implements ITransactionalSystemDescriptorQueryService
{
    private final ISystemDescriptorRepository repository;
    private final ISystemDiscoverer           discoverer;
    private final ISystemStatusChecker        checker;
    private final ModelMapper                 mapper;
    private final Logger                      logger;

    public
    SystemDescriptorQueryService(
        ISystemDescriptorRepository r,
        ISystemDiscoverer           d,
        ISystemStatusChecker        c,
        ModelMapper                 m)
    {
        repository = r;
        discoverer = d;
        checker    = c;
        mapper     = m;
        logger     = LogManager.getLogger(SystemDescriptorQueryService.class);
    }

    @Override
    public CompletionStage<GetSystemDescriptorReply>
    getSystemDescriptor(GetSystemDescriptorRequest request)
    {
        logger.debug("getSystemDescriptor({})",request != null ? request.getRequestId() : null);
        return
            CompletableFuture
                .supplyAsync(() -> Objects.requireNonNull(request,"request"),new CurrentThreadExecutor())
                .thenApply(valid -> repository.findBySystemKey(discoverer.getSystemKey()))
                .thenApply(
                    found ->
                        new GetSystemDescriptorReply(request)
                            .setSuccess(found.isPresent())
                            .setSuccessMessage(found.isPresent() ? "Found system descriptor " + discoverer.getSystemKey() : null)
                            .setFailureMessage(found.isPresent() ? null : "System descriptor " + discoverer.getSystemKey() + " has not been discovered")
                            .setDescriptor(found.map(d -> mapper.map(d,SystemDescriptorData.class)).orElse(null)))
                .exceptionally(
                    e ->
                        new GetSystemDescriptorReply(request)
                            .setSuccess(false)
                            .setFailureMessage("Unable to get the system descriptor: " + e.getMessage())
                            .setException(ExceptionData.of(e)));
    }

    @Override
    public CompletionStage<CheckSystemStatusReply>
    checkSystemStatus(CheckSystemStatusRequest request)
    {
        logger.debug("checkSystemStatus({})",request != null ? request.getRequestId() : null);
        return
            CompletableFuture
                .supplyAsync(() -> Objects.requireNonNull(request,"request"),new CurrentThreadExecutor())
                .thenApply(valid -> repository.findBySystemKey(discoverer.getSystemKey()).orElseGet(discoverer::discover))
                .thenApply(
                    snapshot ->
                        new CheckSystemStatusReply(request)
                            .setSuccess(true)
                            .setSuccessMessage("Checked system " + snapshot.getSystemKey())
                            .setDescriptor(mapper.map(snapshot,SystemDescriptorData.class))
                            .setStatus(checker.check(snapshot)))
                .exceptionally(
                    e ->
                        new CheckSystemStatusReply(request)
                            .setSuccess(false)
                            .setFailureMessage("Unable to check the system status: " + e.getMessage())
                            .setException(ExceptionData.of(e)));
    }
}

//////////////////////////////////////////////////////////////////////////////
