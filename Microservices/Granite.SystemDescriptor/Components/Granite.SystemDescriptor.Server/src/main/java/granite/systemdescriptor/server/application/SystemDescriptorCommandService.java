//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorCommandService.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.server.domain.ISystemDescriptorEvent;
import granite.systemdescriptor.server.domain.ISystemDescriptorEventObserver;
import granite.systemdescriptor.server.domain.ISystemDescriptorRepository;
import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import granite.systemdescriptor.service.requestreply.DiscoverSystemDescriptorReply;
import granite.systemdescriptor.service.requestreply.DiscoverSystemDescriptorRequest;
import granite.systemdescriptor.service.requestreply.SystemDescriptorData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.modelmapper.ModelMapper;
import strata.foundation.core.concurrent.CurrentThreadExecutor;
import strata.foundation.core.event.EventIdentifiersData;
import strata.foundation.core.event.StandardEventType;
import strata.foundation.core.transfer.ExceptionData;

import java.util.AbstractMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public
class SystemDescriptorCommandService
    implements ITransactionalSystemDescriptorCommandService,ISystemDescriptorEventObserver
{
    private final ISystemDescriptorRepository  repository;
    private final ISystemDiscoverer            discoverer;
    private final ISystemDescriptorEventSender sender;
    private final ModelMapper                  mapper;
    private final Logger                       logger;

    public
    SystemDescriptorCommandService(
        ISystemDescriptorRepository  r,
        ISystemDiscoverer            d,
        ISystemDescriptorEventSender s,
        ModelMapper                  m)
    {
        repository = r;
        discoverer = d;
        sender     = s;
        mapper     = m;
        logger     = LogManager.getLogger(SystemDescriptorCommandService.class);
    }

    @Override
    public CompletionStage<DiscoverSystemDescriptorReply>
    discoverSystemDescriptor(DiscoverSystemDescriptorRequest request)
    {
        logger.debug("discoverSystemDescriptor({})",request != null ? request.getRequestId() : null);
        return
            CompletableFuture
                .supplyAsync(() -> Objects.requireNonNull(request,"request"),new CurrentThreadExecutor())
                .thenApply(valid -> store(discoverer.discover()))
                .thenApply(
                    stored ->
                        new DiscoverSystemDescriptorReply(request)
                            .setSuccess(true)
                            .setSuccessMessage(
                                stored.getValue()
                                    ? "System descriptor " + stored.getKey().getSystemKey() + " changed"
                                    : "System descriptor " + stored.getKey().getSystemKey() + " unchanged")
                            .setDescriptor(mapper.map(stored.getKey(),SystemDescriptorData.class))
                            .setChanged(stored.getValue()))
                .exceptionally(
                    e ->
                        new DiscoverSystemDescriptorReply(request)
                            .setSuccess(false)
                            .setFailureMessage("Unable to discover the system: " + rootMessage(e))
                            .setException(ExceptionData.of(e)));
    }

    @Override
    public void
    onEvent(ISystemDescriptorEvent event)
    {
        switch (event.getName())
        {
            case "SystemDescriptorCreated":
                sender.send(toServiceEvent(event,StandardEventType.CREATED));
                break;

            case "SystemDescriptorUpdated":
                sender.send(toServiceEvent(event,StandardEventType.UPDATED));
                break;

            case "SystemDescriptorDestroyed":
                sender.send(toServiceEvent(event,StandardEventType.DESTROYED));
                break;

            default:
                logger.error("Encountered unknown event type: {}",event.getName());
                break;
        }
    }

    @Override
    public void
    onException(Exception e)
    {
        logger.error("Observing SystemDescriptorEvents and caught exception: {}",e.getMessage());
    }

    protected Map.Entry<SystemDescriptor,Boolean>
    store(SystemDescriptor discovered)
    {
        Optional<SystemDescriptor> existing = repository.findBySystemKey(discovered.getSystemKey());

        if (existing.isEmpty())
        {
            SystemDescriptor created = repository.save(discovered).attach(this).notifyCreated();

            logger.info("System descriptor {} created",created.getSystemKey());
            return new AbstractMap.SimpleImmutableEntry<>(created,true);
        }

        SystemDescriptor descriptor = existing.get();
        boolean          changed    = descriptor.rediscover(discovered);
        SystemDescriptor saved      = repository.save(descriptor);

        if (changed)
        {
            saved.attach(this).notifyUpdated();
            logger.info("System descriptor {} changed",saved.getSystemKey());
        }

        return new AbstractMap.SimpleImmutableEntry<>(saved,changed);
    }

    private String
    rootMessage(Throwable e)
    {
        Throwable cause = e;

        while (cause.getCause() != null && cause != cause.getCause())
            cause = cause.getCause();

        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    private SystemDescriptorEvent
    toServiceEvent(ISystemDescriptorEvent domainEvent,StandardEventType eventType)
    {
        return
            SystemDescriptorEvent
                .newBuilder()
                .setEventType(eventType)
                .setIdentifiers(
                    EventIdentifiersData
                        .newBuilder()
                        .setEventId(UUID.randomUUID().toString())
                        .setCorrelationId(domainEvent.getCorrelationId())
                        .setTimestamp(domainEvent.getTimestamp())
                        .build())
                .setSourceType(domainEvent.getSource().getClass().getCanonicalName())
                .setSourceId(domainEvent.getSource().getPrimaryId())
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
