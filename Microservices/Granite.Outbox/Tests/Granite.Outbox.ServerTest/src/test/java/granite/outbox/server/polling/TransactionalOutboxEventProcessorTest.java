//////////////////////////////////////////////////////////////////////////////
// TransactionalOutboxEventProcessorTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.polling;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import strata.foundation.core.inject.IInjector;
import strata.foundation.core.inject.Operation;
import strata.outbox.server.domain.IOutboxEventProcessor;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@Tag("CommitStage")
public
class TransactionalOutboxEventProcessorTest
{
    private AnnotationConfigApplicationContext context;

    @BeforeEach
    public void
    setUp()
    {
        context = new AnnotationConfigApplicationContext(PollingTestConfiguration.class);
    }

    @AfterEach
    public void
    tearDown()
    {
        context.close();
    }

    @Test
    public void
    workerLookupFindsGraniteProcessor()
        throws Exception
    {
        try (Operation operation = new Operation(context.getBean(IInjector.class)))
        {
            assertInstanceOf(
                TransactionalOutboxEventProcessor.class,
                operation.getInstance(IOutboxEventProcessor.class));
        }
    }

    @Test
    public void
    eachProcessorCallRunsInATransaction()
        throws Exception
    {
        PlatformTransactionManager manager = context.getBean(PlatformTransactionManager.class);

        try (Operation operation = new Operation(context.getBean(IInjector.class)))
        {
            operation.getInstance(IOutboxEventProcessor.class).getPending();
        }

        Mockito.verify(manager).getTransaction(Mockito.any(TransactionDefinition.class));
        Mockito.verify(manager).commit(Mockito.any());
    }
}

//////////////////////////////////////////////////////////////////////////////
