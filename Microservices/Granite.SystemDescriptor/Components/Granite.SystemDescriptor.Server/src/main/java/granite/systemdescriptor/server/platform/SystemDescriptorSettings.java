//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorSettings.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import org.springframework.core.env.Environment;

import java.time.Duration;

public
class SystemDescriptorSettings
{
    private boolean  kubernetesEnabled;
    private String   namespace;
    private String   environment;
    private String   writerDatabase;
    private String   readerDatabase;
    private String   databaseUsername;
    private String   databasePassword;
    private int      instanceMetricsPort;
    private int      poolerMetricsPort;
    private Duration timeout;

    public
    SystemDescriptorSettings()
    {
        kubernetesEnabled   = true;
        namespace           = null;
        environment         = null;
        writerDatabase      = null;
        readerDatabase      = null;
        databaseUsername    = null;
        databasePassword    = null;
        instanceMetricsPort = 9187;
        poolerMetricsPort   = 9127;
        timeout             = Duration.ofSeconds(2);
    }

    public static SystemDescriptorSettings
    of(Environment environment)
    {
        return
            new SystemDescriptorSettings()
                .setKubernetesEnabled(environment.getProperty("granite.systemdescriptor.kubernetes.enabled",Boolean.class,true))
                .setNamespace(blankToNull(environment.getProperty("granite.systemdescriptor.namespace")))
                .setEnvironment(environment.getProperty("DEPLOY_ENV",environment.getProperty("granite.systemdescriptor.environment","local")))
                .setWriterDatabase(blankToNull(environment.getProperty("granite.systemdescriptor.databases.writer")))
                .setReaderDatabase(blankToNull(environment.getProperty("granite.systemdescriptor.databases.reader")))
                .setDatabaseUsername(environment.getProperty("spring.datasource.username"))
                .setDatabasePassword(environment.getProperty("spring.datasource.password"))
                .setInstanceMetricsPort(environment.getProperty("granite.systemdescriptor.metrics.instance-port",Integer.class,9187))
                .setPoolerMetricsPort(environment.getProperty("granite.systemdescriptor.metrics.pooler-port",Integer.class,9127))
                .setTimeout(environment.getProperty("granite.systemdescriptor.timeout",Duration.class,Duration.ofSeconds(2)));
    }

    public SystemDescriptorSettings
    setKubernetesEnabled(boolean value)
    {
        kubernetesEnabled = value;
        return this;
    }

    public SystemDescriptorSettings
    setNamespace(String value)
    {
        namespace = value;
        return this;
    }

    public SystemDescriptorSettings
    setEnvironment(String value)
    {
        environment = value;
        return this;
    }

    public SystemDescriptorSettings
    setWriterDatabase(String value)
    {
        writerDatabase = value;
        return this;
    }

    public SystemDescriptorSettings
    setReaderDatabase(String value)
    {
        readerDatabase = value;
        return this;
    }

    public SystemDescriptorSettings
    setDatabaseUsername(String value)
    {
        databaseUsername = value;
        return this;
    }

    public SystemDescriptorSettings
    setDatabasePassword(String value)
    {
        databasePassword = value;
        return this;
    }

    public SystemDescriptorSettings
    setInstanceMetricsPort(int value)
    {
        instanceMetricsPort = value;
        return this;
    }

    public SystemDescriptorSettings
    setPoolerMetricsPort(int value)
    {
        poolerMetricsPort = value;
        return this;
    }

    public SystemDescriptorSettings
    setTimeout(Duration value)
    {
        timeout = value;
        return this;
    }

    public boolean
    isKubernetesEnabled() { return kubernetesEnabled; }

    public String
    getNamespace() { return namespace; }

    public String
    getEnvironment() { return environment; }

    public String
    getWriterDatabase() { return writerDatabase; }

    public String
    getReaderDatabase() { return readerDatabase; }

    public String
    getDatabaseUsername() { return databaseUsername; }

    public String
    getDatabasePassword() { return databasePassword; }

    public int
    getInstanceMetricsPort() { return instanceMetricsPort; }

    public int
    getPoolerMetricsPort() { return poolerMetricsPort; }

    public Duration
    getTimeout() { return timeout; }

    private static String
    blankToNull(String value)
    {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

//////////////////////////////////////////////////////////////////////////////
