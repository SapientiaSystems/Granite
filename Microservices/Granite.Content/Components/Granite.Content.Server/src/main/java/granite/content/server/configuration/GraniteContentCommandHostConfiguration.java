//////////////////////////////////////////////////////////////////////////////
// GraniteContentCommandHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.content.server.configuration;

import granite.content.server.application.IContentSearchEngine;
import granite.content.server.application.ITransactionalContentCommandService;
import granite.content.server.application.KeywordContentSearchEngine;
import granite.content.server.platform.OutboxEventContentEventSender;
import granite.content.server.source.ClasspathContentSource;
import granite.content.server.source.ContentSynchronizer;
import granite.content.server.source.IContentSource;
import granite.content.service.event.IContentEventSender;
import granite.foundation.core.configuration.GraniteIndividualCommandHostConfiguration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.outbox.core.repository.IOutboxEventRepository;

import java.util.List;

@Configuration
@Import({GraniteContentCommandModule.class})
public
class GraniteContentCommandHostConfiguration
    extends GraniteIndividualCommandHostConfiguration
{
    @Bean
    @SingletonScoped
    public IContentSearchEngine
    contentSearchEngine()
    {
        return new KeywordContentSearchEngine();
    }

    @Bean
    @RequestScoped
    public IContentEventSender
    contentEventSender(IOutboxEventRepository repository)
    {
        return new OutboxEventContentEventSender(repository);
    }

    @Bean
    @SingletonScoped
    public ContentSynchronizer
    contentSynchronizer(ObjectProvider<ITransactionalContentCommandService> commandService)
    {
        return new ContentSynchronizer(contentSources(),commandService);
    }

    protected List<IContentSource>
    contentSources()
    {
        return List.of(new ClasspathContentSource());
    }
}

//////////////////////////////////////////////////////////////////////////////
