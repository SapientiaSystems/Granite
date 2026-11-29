//////////////////////////////////////////////////////////////////////////////
// TransactionalOutboxEventProcessor.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.polling;

import org.springframework.transaction.annotation.Transactional;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.outbox.core.repository.OutboxEvent;
import strata.outbox.server.domain.IOutboxEventRouter;
import strata.outbox.server.platform.OutboxEventProcessor;

import java.util.List;

@Transactional
public
class TransactionalOutboxEventProcessor
    extends OutboxEventProcessor
{
    public
    TransactionalOutboxEventProcessor(IOutboxEventRepository repository,IOutboxEventRouter router)
    {
        super(repository,router);
    }

    @Override
    public List<OutboxEvent>
    getPending()
    {
        return super.getPending();
    }

    @Override
    public OutboxEvent
    checkOut(OutboxEvent pending)
    {
        return super.checkOut(pending);
    }

    @Override
    public void
    processEvent(OutboxEvent event)
    {
        super.processEvent(event);
    }
}

//////////////////////////////////////////////////////////////////////////////
