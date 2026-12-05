//////////////////////////////////////////////////////////////////////////////
// GraniteHostConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.configuration;

import granite.foundation.core.security.GraniteJwtCheckSecurity;
import granite.foundation.core.security.GraniteJwtDecoderFactory;
import granite.foundation.core.security.GraniteResourceServerSettings;
import granite.foundation.core.security.JwtCheckMode;
import jakarta.persistence.EntityManagerFactory;
import org.modelmapper.ModelMapper;
import org.modelmapper.Module;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.client.RestOperations;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestScope;
import org.springframework.web.filter.CommonsRequestLoggingFilter;
import strata.foundation.core.configuration.IConfiguration;
import strata.foundation.spring.inject.RequestScoped;
import strata.foundation.spring.inject.SingletonScoped;
import strata.foundation.spring.inject.SpringConfigurationProvider;
import strata.foundation.spring.mapper.StrataModelResolver;
import strata.foundation.spring.mapper.StrataObjectMapperProvider;
import strata.server.core.unitofwork.IUnitOfWorkSynchronizationManager;
import strata.server.spring.health.HealthCheckConfiguration;
import strata.server.spring.repository.LocalContainerEntityManagerFactoryBeanProvider;
import strata.server.spring.service.ServiceConfiguration;
import strata.server.spring.unitofwork.ISpringUnitOfWorkManager;
import strata.server.spring.unitofwork.JpaUnitOfWork;
import strata.server.spring.unitofwork.JpaUnitOfWorkManager;
import strata.server.spring.unitofwork.SpringUnitOfWorkSynchronizationManager;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Configuration
@EnableTransactionManagement
@EnableWebSecurity
@Import({
    HealthCheckConfiguration.class,
    ServiceConfiguration.class,
    SpringDocConfigProperties.class,
    StrataModelResolver.class})
public abstract
class GraniteHostConfiguration
    implements BeanFactoryAware
{
    private BeanFactory beanFactory;

    @Override
    public void
    setBeanFactory(BeanFactory factory)
    {
        beanFactory = factory;
    }

    @Bean
    public BeanFactoryPostProcessor
    beanFactoryPostProcessor()
    {
        return
            factory ->
            {
                SecurityContextHolder.setStrategyName(SecurityContextHolder.MODE_INHERITABLETHREADLOCAL);
                factory.registerScope("request",new RequestScope());
            };
    }

    @Bean
    @SingletonScoped
    public IConfiguration
    configuration(Environment environment)
    {
        return new SpringConfigurationProvider(environment).get();
    }

    @Bean
    @SingletonScoped
    public ModelMapper
    mapper()
    {
        return configureMapper(createMapper(contributions(Module.class)));
    }

    @Bean
    @SingletonScoped
    public Clock
    clock()
    {
        return Clock.systemUTC();
    }

    @Bean
    public CommonsRequestLoggingFilter
    requestLoggingFilter()
    {
        CommonsRequestLoggingFilter filter = createRequestLoggingFilter();

        filter.setIncludeQueryString(true);
        filter.setIncludePayload(false);
        filter.setIncludeHeaders(false);
        filter.setAfterMessagePrefix("REQUEST DATA: ");
        return filter;
    }

    @Bean
    public SecurityFilterChain
    securityFilterChain(
        HttpSecurity http,
        JwtDecoder   jwtDecoder,
        Environment  environment)
        throws Exception
    {
        return
            new GraniteJwtCheckSecurity()
                .jwtCheckChain(
                    http,
                    jwtDecoder,
                    JwtCheckMode.REQUIRED,
                    collectTokenlessPathPatterns(contributions(GraniteTokenlessPaths.class),environment));
    }

    @Bean
    @SingletonScoped
    public JwtDecoder
    jwtDecoder(Environment environment,ObjectProvider<SslBundles> sslBundles)
    {
        return createJwtDecoder(environment,contributions(ILocalJwkSetSource.class),sslBundles);
    }

    @Bean
    @SingletonScoped
    public ObjectMapperProvider
    objectMapperProvider(SpringDocConfigProperties properties)
    {
        return new StrataObjectMapperProvider(properties);
    }

    @Bean
    @SingletonScoped
    public SpringDocConfigProperties
    springDocConfigProperties()
    {
        return new SpringDocConfigProperties();
    }

    @Bean
    @SingletonScoped
    public LocalContainerEntityManagerFactoryBean
    localContainerEntityManagerFactoryBean(IConfiguration configuration)
    {
        return new LocalContainerEntityManagerFactoryBeanProvider(configuration).get();
    }

    @Bean
    @RequestScoped
    public ISpringUnitOfWorkManager
    unitOfWorkManager(JpaUnitOfWork unitOfWork)
    {
        return new JpaUnitOfWorkManager(unitOfWork);
    }

    @Bean
    @RequestScoped
    public JpaUnitOfWork
    unitOfWork(EntityManagerFactory factory)
    {
        return new JpaUnitOfWork(factory);
    }

    @Bean
    @RequestScoped
    public IUnitOfWorkSynchronizationManager
    synchronizer()
    {
        return new SpringUnitOfWorkSynchronizationManager();
    }

    protected ModelMapper
    configureMapper(ModelMapper mapper)
    {
        return mapper;
    }

    protected List<String>
    getTokenlessPathPatterns(Environment environment)
    {
        return new GraniteJwtCheckSecurity().defaultTokenlessPaths(environment);
    }

    protected ModelMapper
    createMapper(List<Module> modules)
    {
        ModelMapper mapper = new ModelMapper();

        modules.forEach(mapper::registerModule);
        return mapper;
    }

    protected JwtDecoder
    createJwtDecoder(
        Environment                environment,
        List<ILocalJwkSetSource>   localJwkSetSources,
        ObjectProvider<SslBundles> sslBundles)
    {
        GraniteResourceServerSettings settings = GraniteResourceServerSettings.from(environment);
        GraniteJwtDecoderFactory      factory  = new GraniteJwtDecoderFactory();

        if (!localJwkSetSources.isEmpty() && settings.getJwkSetUri().isEmpty())
            return factory.create(localJwkSetSources.get(0).getPublicJwkSet(),settings);

        return factory.create(settings,createJwkSetRestOperations(sslBundles,environment));
    }

    protected CommonsRequestLoggingFilter
    createRequestLoggingFilter()
    {
        return new CommonsRequestLoggingFilter();
    }

    protected List<String>
    collectTokenlessPathPatterns(List<GraniteTokenlessPaths> tokenlessPaths,Environment environment)
    {
        LinkedHashSet<String> patterns = new LinkedHashSet<>(getTokenlessPathPatterns(environment));

        tokenlessPaths.forEach(paths -> patterns.addAll(paths.patterns()));
        return new ArrayList<>(patterns);
    }

    protected RestOperations
    createJwkSetRestOperations(ObjectProvider<SslBundles> sslBundles,Environment environment)
    {
        String bundle = environment.getProperty(GraniteResourceServerSettings.SSL_BUNDLE,"");

        if (bundle.isBlank() || sslBundles == null)
            return new RestTemplate();

        return
            new RestTemplateBuilder()
                .sslBundle(sslBundles.getObject().getBundle(bundle))
                .build();
    }

    private <T> List<T>
    contributions(Class<T> type)
    {
        return beanFactory == null ? List.of() : beanFactory.getBeanProvider(type).orderedStream().toList();
    }
}

//////////////////////////////////////////////////////////////////////////////
