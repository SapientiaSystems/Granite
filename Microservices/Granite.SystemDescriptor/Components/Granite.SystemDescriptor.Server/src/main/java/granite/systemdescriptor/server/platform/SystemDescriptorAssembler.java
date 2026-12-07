//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorAssembler.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.domain.DatabaseDescriptor;
import granite.systemdescriptor.server.domain.FrontEndDescriptor;
import granite.systemdescriptor.server.domain.ServiceDescriptor;
import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.requestreply.DatabaseAccess;
import granite.systemdescriptor.service.requestreply.DatabaseType;
import granite.systemdescriptor.service.requestreply.ServiceRole;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.ContainerPort;
import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.HTTPGetAction;
import io.fabric8.kubernetes.api.model.IntOrString;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.networking.v1.IngressRule;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

public
class SystemDescriptorAssembler
{
    public static final String SYSTEM_LABEL       = "system";
    public static final String MICROSERVICE_LABEL = "microservice";
    public static final String ROLE_LABEL         = "role";
    public static final String WEB_MICROSERVICE   = "web";

    private static final List<String> HOST_SUFFIXES =
        List.of("commandhost","queryhost","servicehost","userhost","adminhost","apphost","clienthost");

    private final SystemDescriptorSettings settings;
    private final Clock                    clock;

    public
    SystemDescriptorAssembler(SystemDescriptorSettings s,Clock c)
    {
        settings = s;
        clock    = c;
    }

    public SystemDescriptor
    assemble(KubernetesInventory inventory)
    {
        Set<FrontEndDescriptor> frontends = new TreeSet<>();
        Set<ServiceDescriptor>  services  = new TreeSet<>();

        for (Deployment deployment : inventory.getDeployments())
        {
            Map<String,String> labels = labels(deployment);

            if (!labels.containsKey(SYSTEM_LABEL) || !settings.getSystems().contains(labels.get(SYSTEM_LABEL)) || !labels.containsKey(MICROSERVICE_LABEL))
                continue;

            if (WEB_MICROSERVICE.equals(labels.get(MICROSERVICE_LABEL)))
                frontends.add(toFrontEnd(deployment,inventory));
            else
                services.add(toService(deployment,inventory));
        }

        return
            new SystemDescriptor()
                .setSystemKey(inventory.getNamespace())
                .setEnvironment(settings.getEnvironment())
                .setDiscovered(Instant.now(clock))
                .setKubernetes(inventory.isAvailable())
                .setFrontends(frontends)
                .setServices(services)
                .setDatabases(toDatabases(inventory));
    }

    public String
    displayName(String name)
    {
        String stripped = withoutPrefix(name);

        return
            Arrays
                .stream(stripped.split("-"))
                .map(SystemDescriptorAssembler::displayWord)
                .filter(w -> !w.isEmpty())
                .collect(Collectors.joining(" "));
    }

    private FrontEndDescriptor
    toFrontEnd(Deployment deployment,KubernetesInventory inventory)
    {
        String      name  = deployment.getMetadata().getName();
        Set<String> hosts = hosts(deployment,inventory);
        Container   main  = mainContainer(deployment);

        return
            new FrontEndDescriptor()
                .setName(name)
                .setDisplayName(displayName(name))
                .setDeployment(name)
                .setImage(main == null ? null : main.getImage())
                .setMinReplicas(minReplicas(deployment,inventory))
                .setMaxReplicas(maxReplicas(deployment,inventory))
                .setSelector(selector(deployment))
                .setHealthPath(healthPath(main))
                .setPort(healthPort(main))
                .setScheme(healthScheme(main))
                .setApplication(hosts.isEmpty() ? labels(deployment).get(ROLE_LABEL) : hosts.iterator().next().split("\\.")[0])
                .setHosts(hosts);
    }

    private ServiceDescriptor
    toService(Deployment deployment,KubernetesInventory inventory)
    {
        String      name   = deployment.getMetadata().getName();
        Container   main   = mainContainer(deployment);
        Set<String> hosted = hostedServices(deployment,inventory);

        return
            new ServiceDescriptor()
                .setName(name)
                .setDisplayName(displayName(name))
                .setDeployment(name)
                .setImage(main == null ? null : main.getImage())
                .setMinReplicas(minReplicas(deployment,inventory))
                .setMaxReplicas(maxReplicas(deployment,inventory))
                .setSelector(selector(deployment))
                .setHealthPath(healthPath(main))
                .setPort(healthPort(main))
                .setScheme(healthScheme(main))
                .setRole(role(labels(deployment)))
                .setHostedServices(hosted)
                .setGrouped(hosted.size() > 1);
    }

    private Set<DatabaseDescriptor>
    toDatabases(KubernetesInventory inventory)
    {
        Set<DatabaseDescriptor> databases = new TreeSet<>();
        Map<String,String>      names     = new TreeMap<>();

        for (GenericKubernetesResource cluster : inventory.getClusters())
        {
            String name     = cluster.getMetadata().getName();
            String database = string(cluster.get("spec","bootstrap","initdb","database"));

            names.put(name,database);
            databases.add(
                new DatabaseDescriptor()
                    .setName(name)
                    .setDisplayName("PostgreSQL " + name)
                    .setType(DatabaseType.CNPG_CLUSTER)
                    .setEndpoint(name + "-rw:5432")
                    .setDatabase(database)
                    .setAccess(DatabaseAccess.READ_WRITE)
                    .setInstances(integer(cluster.get("spec","instances"),1))
                    .setMaxConnections(nullableInteger(cluster.get("spec","postgresql","parameters","max_connections"))));
        }

        for (GenericKubernetesResource pooler : inventory.getPoolers())
        {
            String name    = pooler.getMetadata().getName();
            String cluster = string(pooler.get("spec","cluster","name"));
            String type    = string(pooler.get("spec","type"));

            databases.add(
                new DatabaseDescriptor()
                    .setName(name)
                    .setDisplayName("PgBouncer " + name)
                    .setType(DatabaseType.POOLER)
                    .setEndpoint(name + ":5432")
                    .setDatabase(names.get(cluster))
                    .setAccess("ro".equals(type) || "r".equals(type) ? DatabaseAccess.READ_ONLY : DatabaseAccess.READ_WRITE)
                    .setInstances(integer(pooler.get("spec","instances"),1))
                    .setCluster(cluster));
        }

        inventory
            .getDeployments()
            .stream()
            .filter(d -> labels(d).containsKey("app") && settings.getPgBouncerApps().contains(labels(d).get("app")))
            .forEach(
                d ->
                    databases.add(
                        new DatabaseDescriptor()
                            .setName(d.getMetadata().getName())
                            .setDisplayName("PgBouncer " + d.getMetadata().getName())
                            .setType(DatabaseType.POOLER)
                            .setEndpoint(d.getMetadata().getName() + ":5432")
                            .setAccess(DatabaseAccess.READ_WRITE)
                            .setInstances(replicas(d))));

        if (inventory.getClusters().isEmpty())
        {
            external("writer",settings.getWriterDatabase(),DatabaseAccess.READ_WRITE).ifPresent(databases::add);

            if (!Objects.equals(settings.getReaderDatabase(),settings.getWriterDatabase()))
                external("reader",settings.getReaderDatabase(),DatabaseAccess.READ_ONLY).ifPresent(databases::add);
        }

        return databases;
    }

    private Optional<DatabaseDescriptor>
    external(String name,String location,DatabaseAccess access)
    {
        if (location == null)
            return Optional.empty();

        int    slash    = location.indexOf('/');
        String endpoint = slash < 0 ? location : location.substring(0,slash);
        String database = slash < 0 ? null : location.substring(slash + 1);

        return
            Optional.of(
                new DatabaseDescriptor()
                    .setName(name)
                    .setDisplayName("PostgreSQL " + name)
                    .setType(DatabaseType.EXTERNAL)
                    .setEndpoint(endpoint.contains(":") ? endpoint : endpoint + ":5432")
                    .setDatabase(database)
                    .setAccess(access)
                    .setInstances(1));
    }

    private Set<String>
    hostedServices(Deployment deployment,KubernetesInventory inventory)
    {
        Map<String,String> podLabels    = podLabels(deployment);
        String             microservice = labels(deployment).get(MICROSERVICE_LABEL);

        return
            inventory
                .getServices()
                .stream()
                .filter(s -> s.getSpec() != null && KubernetesInventory.matches(s.getSpec().getSelector(),podLabels))
                .map(s -> logicalService(s.getMetadata().getName()))
                .filter(Objects::nonNull)
                .filter(s -> !s.equals(microservice))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private Set<String>
    hosts(Deployment deployment,KubernetesInventory inventory)
    {
        Map<String,String> podLabels = podLabels(deployment);
        Set<String>        services  =
            inventory
                .getServices()
                .stream()
                .filter(s -> s.getSpec() != null && KubernetesInventory.matches(s.getSpec().getSelector(),podLabels))
                .map(s -> s.getMetadata().getName())
                .collect(Collectors.toSet());
        Set<String>        hosts     = new TreeSet<>();

        for (Ingress ingress : inventory.getIngresses())
        {
            if (ingress.getSpec() == null || ingress.getSpec().getRules() == null)
                continue;

            for (IngressRule rule : ingress.getSpec().getRules())
            {
                if (rule.getHost() == null || rule.getHttp() == null || rule.getHttp().getPaths() == null)
                    continue;

                boolean routed =
                    rule
                        .getHttp()
                        .getPaths()
                        .stream()
                        .anyMatch(
                            p ->
                                p.getBackend() != null &&
                                p.getBackend().getService() != null &&
                                services.contains(p.getBackend().getService().getName()));

                if (routed)
                    hosts.add(rule.getHost());
            }
        }

        return hosts;
    }

    private String
    withoutPrefix(String name)
    {
        return
            settings
                .getNamePrefixes()
                .stream()
                .filter(name::startsWith)
                .max(Comparator.comparingInt(String::length))
                .map(p -> name.substring(p.length()))
                .orElse(name);
    }

    private String
    logicalService(String serviceName)
    {
        String stripped = withoutPrefix(serviceName);
        int    dash     = stripped.lastIndexOf('-');

        if (dash < 0 || !HOST_SUFFIXES.contains(stripped.substring(dash + 1)))
            return null;

        return stripped.substring(0,dash);
    }

    private static ServiceRole
    role(Map<String,String> labels)
    {
        String microservice = labels.getOrDefault(MICROSERVICE_LABEL,"");
        String role         = labels.getOrDefault(ROLE_LABEL,"");

        return
            switch (microservice)
            {
                case "gateway"            -> ServiceRole.GATEWAY;
                case "frontendcontroller" -> ServiceRole.FRONTENDCONTROLLER;
                case "outbox"             -> ServiceRole.OUTBOX;
                default                   ->
                    switch (role)
                    {
                        case "command" -> ServiceRole.COMMAND;
                        case "query"   -> ServiceRole.QUERY;
                        case "service" -> ServiceRole.SERVICE;
                        default        -> null;
                    };
            };
    }

    private static int
    minReplicas(Deployment deployment,KubernetesInventory inventory)
    {
        return
            inventory
                .findAutoscaler(deployment.getMetadata().getName())
                .map(HorizontalPodAutoscaler::getSpec)
                .map(s -> s.getMinReplicas() == null ? 1 : s.getMinReplicas())
                .orElse(replicas(deployment));
    }

    private static int
    maxReplicas(Deployment deployment,KubernetesInventory inventory)
    {
        return
            inventory
                .findAutoscaler(deployment.getMetadata().getName())
                .map(h -> h.getSpec().getMaxReplicas())
                .orElse(replicas(deployment));
    }

    private static int
    replicas(Deployment deployment)
    {
        return
            deployment.getSpec() == null || deployment.getSpec().getReplicas() == null
                ? 1
                : deployment.getSpec().getReplicas();
    }

    private static Map<String,String>
    labels(Deployment deployment)
    {
        return
            deployment.getMetadata().getLabels() == null
                ? Map.of()
                : deployment.getMetadata().getLabels();
    }

    private static Map<String,String>
    selector(Deployment deployment)
    {
        if (deployment.getSpec() == null || deployment.getSpec().getSelector() == null)
            return new TreeMap<>();

        Map<String,String> labels = deployment.getSpec().getSelector().getMatchLabels();

        return labels == null ? new TreeMap<>() : new TreeMap<>(labels);
    }

    private static Map<String,String>
    podLabels(Deployment deployment)
    {
        if (deployment.getSpec() == null ||
            deployment.getSpec().getTemplate() == null ||
            deployment.getSpec().getTemplate().getMetadata() == null ||
            deployment.getSpec().getTemplate().getMetadata().getLabels() == null)
            return Map.of();

        return deployment.getSpec().getTemplate().getMetadata().getLabels();
    }

    private static Container
    mainContainer(Deployment deployment)
    {
        if (deployment.getSpec() == null ||
            deployment.getSpec().getTemplate() == null ||
            deployment.getSpec().getTemplate().getSpec() == null ||
            deployment.getSpec().getTemplate().getSpec().getContainers() == null ||
            deployment.getSpec().getTemplate().getSpec().getContainers().isEmpty())
            return null;

        return deployment.getSpec().getTemplate().getSpec().getContainers().get(0);
    }

    private static HTTPGetAction
    readiness(Container container)
    {
        if (container == null || container.getReadinessProbe() == null)
            return null;

        return container.getReadinessProbe().getHttpGet();
    }

    private static String
    healthPath(Container container)
    {
        HTTPGetAction action = readiness(container);

        return action == null ? null : action.getPath();
    }

    private static String
    healthScheme(Container container)
    {
        HTTPGetAction action = readiness(container);

        return action == null || action.getScheme() == null ? null : action.getScheme().toLowerCase();
    }

    private static int
    healthPort(Container container)
    {
        HTTPGetAction action = readiness(container);
        IntOrString   port   = action == null ? null : action.getPort();

        if (port != null && port.getIntVal() != null)
            return port.getIntVal();

        if (container == null || container.getPorts() == null || container.getPorts().isEmpty())
            return 0;

        String name = port == null ? null : port.getStrVal();

        return
            container
                .getPorts()
                .stream()
                .filter(p -> name == null || name.equals(p.getName()))
                .map(ContainerPort::getContainerPort)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(0);
    }

    private static String
    displayWord(String word)
    {
        String base = word;

        if (HOST_SUFFIXES.contains(word))
            base = word.substring(0,word.length() - "host".length());

        if (base.equals("frontendcontroller"))
            return "FrontEndController";

        return base.isEmpty() ? base : Character.toUpperCase(base.charAt(0)) + base.substring(1);
    }

    private static String
    string(Object value)
    {
        return value == null ? null : value.toString();
    }

    private static int
    integer(Object value,int fallback)
    {
        Integer parsed = nullableInteger(value);

        return parsed == null ? fallback : parsed;
    }

    private static Integer
    nullableInteger(Object value)
    {
        if (value instanceof Number number)
            return number.intValue();

        try
        {
            return value == null ? null : Integer.valueOf(value.toString().trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
