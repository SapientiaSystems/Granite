//////////////////////////////////////////////////////////////////////////////
// PollingTestConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.polling;

import org.mockito.Mockito;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.SimpleTransactionStatus;
import strata.foundation.core.inject.IInjector;
import strata.foundation.spring.inject.OperationScoped;
import strata.foundation.spring.inject.ScopeConfiguration;
import strata.foundation.spring.inject.SpringInjector;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.outbox.server.domain.IOutboxEventProcessor;
import strata.outbox.server.domain.IOutboxEventRouter;
import strata.outbox.server.platform.OutboxEventProcessor;

import java.util.List;

@Configuration
@EnableTransactionManagement(proxyTargetClass = true)
@Import({ScopeConfiguration.class,GranitePollingConfiguration.class})
public
class PollingTestConfiguration
{
    @Bean
    public PlatformTransactionManager
    transactionManager()
    {
        PlatformTransactionManager manager = Mockito.mock(PlatformTransactionManager.class);

        Mockito.when(manager.getTransaction(Mockito.any())).thenReturn(new SimpleTransactionStatus());
        return manager;
    }

    @Bean
    public IInjector
    injector(ApplicationContext context)
    {
        return new SpringInjector(context);
    }

    @Bean
    public IOutboxEventRepository
    outboxEventRepository()
    {
        IOutboxEventRepository repository = Mockito.mock(IOutboxEventRepository.class);

        Mockito
            .when(repository.findAllByStatusOrderByCreated(Mockito.any(),Mockito.anyInt()))
            .thenReturn(List.of());
        return repository;
    }

    @Bean
    public IOutboxEventRouter
    router()
    {
        return Mockito.mock(IOutboxEventRouter.class);
    }

    @Bean
    @OperationScoped
    public IOutboxEventProcessor
    processor(IOutboxEventRepository repository,IOutboxEventRouter router)
    {
        return new OutboxEventProcessor(repository,router);
    }
}

//////////////////////////////////////////////////////////////////////////////
