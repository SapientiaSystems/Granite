//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorSynchronizer.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.application.ITransactionalSystemDescriptorCommandService;
import granite.systemdescriptor.service.requestreply.DiscoverSystemDescriptorReply;
import granite.systemdescriptor.service.requestreply.DiscoverSystemDescriptorRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.web.context.request.RequestContextHolder;
import strata.server.spring.inject.RequestAttributeMap;

import java.util.concurrent.atomic.AtomicBoolean;

public
class SystemDescriptorSynchronizer
    implements ApplicationListener<ContextRefreshedEvent>
{
    private final ObjectProvider<ITransactionalSystemDescriptorCommandService> commandService;
    private final AtomicBoolean                                                done;
    private final Logger                                                       logger;

    public
    SystemDescriptorSynchronizer(ObjectProvider<ITransactionalSystemDescriptorCommandService> service)
    {
        commandService = service;
        done           = new AtomicBoolean(false);
        logger         = LogManager.getLogger(SystemDescriptorSynchronizer.class);
    }

    @Override
    public void
    onApplicationEvent(ContextRefreshedEvent event)
    {
        if (done.compareAndSet(false,true))
            synchronize();
    }

    public void
    synchronize()
    {
        boolean owned = RequestContextHolder.getRequestAttributes() == null;

        if (owned)
            RequestContextHolder.setRequestAttributes(new RequestAttributeMap());

        try
        {
            DiscoverSystemDescriptorReply reply =
                commandService
                    .getObject()
                    .discoverSystemDescriptor(new DiscoverSystemDescriptorRequest())
                    .toCompletableFuture()
                    .join();

            if (reply.isSuccess())
                logger.info("System descriptor discovered: {}",reply.getSuccessMessage());
            else
                logger.warn("System descriptor not discovered: {}",reply.getFailureMessage());
        }
        catch (RuntimeException e)
        {
            logger.warn("System descriptor discovery failed: {}",e.getMessage());
        }
        finally
        {
            if (owned)
                RequestContextHolder.resetRequestAttributes();
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
