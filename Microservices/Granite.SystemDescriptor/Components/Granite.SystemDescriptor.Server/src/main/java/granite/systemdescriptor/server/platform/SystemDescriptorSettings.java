//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorSettings.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import org.springframework.core.env.Environment;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

public
class SystemDescriptorSettings
{
    public static final String DEFAULT_SYSTEM = "granite";

    private List<String> systems;
    private List<String> infraSystems;
    private List<String> pgBouncerApps;
    private List<String> namePrefixes;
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
        systems             = List.of(DEFAULT_SYSTEM);
        infraSystems        = null;
        pgBouncerApps       = null;
        namePrefixes        = null;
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
                .setSystems(listOf(environment.getProperty("granite.systemdescriptor.systems")))
                .setInfraSystems(listOf(environment.getProperty("granite.systemdescriptor.infra-systems")))
                .setPgBouncerApps(listOf(environment.getProperty("granite.systemdescriptor.pgbouncer-apps")))
                .setNamePrefixes(listOf(environment.getProperty("granite.systemdescriptor.name-prefixes")))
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
    setSystems(List<String> value)
    {
        systems = value == null || value.isEmpty() ? List.of(DEFAULT_SYSTEM) : List.copyOf(value);
        return this;
    }

    public SystemDescriptorSettings
    setInfraSystems(List<String> value)
    {
        infraSystems = value == null || value.isEmpty() ? null : List.copyOf(value);
        return this;
    }

    public SystemDescriptorSettings
    setPgBouncerApps(List<String> value)
    {
        pgBouncerApps = value == null || value.isEmpty() ? null : List.copyOf(value);
        return this;
    }

    public SystemDescriptorSettings
    setNamePrefixes(List<String> value)
    {
        namePrefixes = value == null || value.isEmpty() ? null : List.copyOf(value);
        return this;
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

    public List<String>
    getSystems() { return systems; }

    public List<String>
    getInfraSystems() { return infraSystems != null ? infraSystems : derived("-infra"); }

    public List<String>
    getPgBouncerApps() { return pgBouncerApps != null ? pgBouncerApps : derived("-pgbouncer"); }

    public List<String>
    getNamePrefixes() { return namePrefixes != null ? namePrefixes : derived("-"); }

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

    public static List<String>
    listOf(String value)
    {
        if (value == null)
            return List.of();

        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private List<String>
    derived(String suffix)
    {
        return systems.stream().map(s -> s + suffix).toList();
    }

    private static String
    blankToNull(String value)
    {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

//////////////////////////////////////////////////////////////////////////////
