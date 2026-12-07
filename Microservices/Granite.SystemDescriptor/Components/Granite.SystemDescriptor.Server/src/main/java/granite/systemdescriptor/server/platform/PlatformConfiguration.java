//////////////////////////////////////////////////////////////////////////////
// PlatformConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.application.IPodLogReader;
import granite.systemdescriptor.server.application.ISystemDiscoverer;
import granite.systemdescriptor.server.application.ISystemStatusChecker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import strata.foundation.spring.inject.SingletonScoped;

import java.time.Clock;

@Configuration
public
class PlatformConfiguration
{
    @Bean
    @SingletonScoped
    public SystemDescriptorSettings
    systemDescriptorSettings(Environment environment)
    {
        return SystemDescriptorSettings.of(environment);
    }

    @Bean(destroyMethod = "close")
    @SingletonScoped
    public KubernetesInventoryReader
    kubernetesInventoryReader(SystemDescriptorSettings settings)
    {
        return new KubernetesInventoryReader(settings);
    }

    @Bean
    @SingletonScoped
    public ISystemDiscoverer
    systemDiscoverer(KubernetesInventoryReader reader,SystemDescriptorSettings settings,Clock clock)
    {
        return new KubernetesSystemDiscoverer(reader,new SystemDescriptorAssembler(settings,clock));
    }

    @Bean
    @SingletonScoped
    public ISystemStatusChecker
    systemStatusChecker(KubernetesInventoryReader reader,SystemDescriptorSettings settings,Clock clock)
    {
        return
            new KubernetesSystemStatusChecker(
                reader,
                new SystemDescriptorAssembler(settings,clock),
                new SystemStatusAssembler(clock),
                new HttpMetricsReader(settings.getTimeout()),
                new JdbcExternalDatabaseProbe(settings),
                settings);
    }

    @Bean
    @SingletonScoped
    public IPodLogReader
    podLogReader(KubernetesInventoryReader reader,SystemDescriptorSettings settings)
    {
        return new KubernetesPodLogReader(reader,new PodLogParser(),settings);
    }
}

//////////////////////////////////////////////////////////////////////////////
