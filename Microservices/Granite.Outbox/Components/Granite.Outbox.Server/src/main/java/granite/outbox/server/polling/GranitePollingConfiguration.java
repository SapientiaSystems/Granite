//////////////////////////////////////////////////////////////////////////////
// GranitePollingConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.outbox.server.polling;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.outbox.server.domain.IOutboxEventProcessor;
import strata.outbox.server.domain.IOutboxEventRouter;

@Configuration
public
class GranitePollingConfiguration
{
    @Bean
    @Primary
    @SingletonScoped
    public IOutboxEventProcessor
    transactionalOutboxEventProcessor(IOutboxEventRepository repository,IOutboxEventRouter router)
    {
        return new TransactionalOutboxEventProcessor(repository,router);
    }
}

//////////////////////////////////////////////////////////////////////////////
