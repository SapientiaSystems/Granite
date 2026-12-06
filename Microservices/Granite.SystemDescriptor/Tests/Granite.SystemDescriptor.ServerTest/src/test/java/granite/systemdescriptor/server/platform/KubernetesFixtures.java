//////////////////////////////////////////////////////////////////////////////
// KubernetesFixtures.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.GenericKubernetesResourceBuilder;
import io.fabric8.kubernetes.api.model.IntOrString;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodBuilder;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder;
import io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler;
import io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscalerBuilder;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.networking.v1.IngressBuilder;

import java.util.List;
import java.util.Map;

public
class KubernetesFixtures
{
    public static KubernetesInventory
    inventory()
    {
        return
            new KubernetesInventory()
                .setAvailable(true)
                .setNamespace("granite-local")
                .setDeployments(
                    List.of(
                        deployment("granite-identity-commandhost","identity","command",8103,2,1),
                        deployment("granite-help-queryhost","help","query",8102,1,1),
                        deployment("granite-gateway-servicehost","gateway","servicehost",8181,1,1),
                        deployment("granite-web-apphost","web","apphost",443,1,1),
                        deployment("granite-oauth2-mock",null,"test-support",8080,1,1)))
                .setAutoscalers(
                    List.of(
                        autoscaler("granite-identity-commandhost",1,2),
                        autoscaler("granite-help-queryhost",1,2),
                        autoscaler("granite-gateway-servicehost",1,2),
                        autoscaler("granite-web-apphost",1,2)))
                .setServices(
                    List.of(
                        service("granite-user-commandhost","granite-identity-commandhost"),
                        service("granite-session-commandhost","granite-identity-commandhost"),
                        service("granite-client-commandhost","granite-identity-commandhost"),
                        service("granite-content-queryhost","granite-help-queryhost"),
                        service("granite-gateway-servicehost","granite-gateway-servicehost"),
                        service("granite-web-apphost","granite-web-apphost")))
                .setIngresses(List.of(ingress("granite.localhost","granite-web-apphost")))
                .setPods(
                    List.of(
                        pod("granite-identity-commandhost-a",Map.of("app","granite-identity-commandhost"),true,"10.0.0.1"),
                        pod("granite-identity-commandhost-b",Map.of("app","granite-identity-commandhost"),false,"10.0.0.2"),
                        pod("granite-help-queryhost-a",Map.of("app","granite-help-queryhost"),true,"10.0.0.3"),
                        pod("granite-gateway-servicehost-a",Map.of("app","granite-gateway-servicehost"),true,"10.0.0.4"),
                        pod("granite-web-apphost-a",Map.of("app","granite-web-apphost"),true,"10.0.0.5"),
                        pod("granite-db-1",Map.of("cnpg.io/cluster","granite-db","cnpg.io/podRole","instance","cnpg.io/instanceRole","primary"),true,"10.0.1.1"),
                        pod("granite-db-2",Map.of("cnpg.io/cluster","granite-db","cnpg.io/podRole","instance","cnpg.io/instanceRole","replica"),true,"10.0.1.2"),
                        pod("granite-db-3",Map.of("cnpg.io/cluster","granite-db","cnpg.io/podRole","instance","cnpg.io/instanceRole","replica"),false,"10.0.1.3"),
                        pod("granite-db-rw-local-a",Map.of("cnpg.io/poolerName","granite-db-rw-local"),true,"10.0.2.1")))
                .setClusters(
                    List.of(
                        resource(
                            "Cluster",
                            "granite-db",
                            Map.of(
                                "instances",3,
                                "bootstrap",Map.of("initdb",Map.of("database","granite-db-local")),
                                "postgresql",Map.of("parameters",Map.of("max_connections","250"))))))
                .setPoolers(
                    List.of(
                        resource(
                            "Pooler",
                            "granite-db-rw-local",
                            Map.of("instances",2,"type","rw","cluster",Map.of("name","granite-db")))));
    }

    public static Deployment
    deployment(String name,String microservice,String role,int port,int replicas,int ready)
    {
        Map<String,String> labels =
            microservice == null
                ? Map.of("app",name,"system","granite","role",role)
                : Map.of("app",name,"system","granite","microservice",microservice,"role",role);

        return
            new DeploymentBuilder()
                .withNewMetadata().withName(name).withLabels(labels).endMetadata()
                .withNewSpec()
                    .withReplicas(replicas)
                    .withNewSelector().withMatchLabels(Map.of("app",name)).endSelector()
                    .withNewTemplate()
                        .withNewMetadata().withLabels(Map.of("app",name)).endMetadata()
                        .withNewSpec()
                            .addNewContainer()
                                .withName(name)
                                .withImage("ghcr.io/example/" + name + ":1")
                                .addNewPort().withContainerPort(port).endPort()
                                .withNewReadinessProbe()
                                    .withNewHttpGet().withPath("/health/readiness").withPort(new IntOrString(port)).withScheme("HTTPS").endHttpGet()
                                .endReadinessProbe()
                            .endContainer()
                        .endSpec()
                    .endTemplate()
                .endSpec()
                .withNewStatus().withReplicas(replicas).withReadyReplicas(ready).endStatus()
                .build();
    }

    public static HorizontalPodAutoscaler
    autoscaler(String deployment,int min,int max)
    {
        return
            new HorizontalPodAutoscalerBuilder()
                .withNewMetadata().withName(deployment).endMetadata()
                .withNewSpec()
                    .withMinReplicas(min)
                    .withMaxReplicas(max)
                    .withNewScaleTargetRef().withKind("Deployment").withName(deployment).withApiVersion("apps/v1").endScaleTargetRef()
                .endSpec()
                .build();
    }

    public static Service
    service(String name,String app)
    {
        return
            new ServiceBuilder()
                .withNewMetadata().withName(name).endMetadata()
                .withNewSpec().withSelector(Map.of("app",app)).endSpec()
                .build();
    }

    public static Ingress
    ingress(String host,String service)
    {
        return
            new IngressBuilder()
                .withNewMetadata().withName("granite-ingress").endMetadata()
                .withNewSpec()
                    .addNewRule()
                        .withHost(host)
                        .withNewHttp()
                            .addNewPath()
                                .withPath("/")
                                .withPathType("Prefix")
                                .withNewBackend().withNewService().withName(service).endService().endBackend()
                            .endPath()
                        .endHttp()
                    .endRule()
                .endSpec()
                .build();
    }

    public static Pod
    pod(String name,Map<String,String> labels,boolean ready,String ip)
    {
        return
            new PodBuilder()
                .withNewMetadata().withName(name).withLabels(labels).endMetadata()
                .withNewSpec().withNodeName("docker-desktop").endSpec()
                .withNewStatus()
                    .withPhase("Running")
                    .withPodIP(ip)
                    .withStartTime("2026-12-06T10:00:00Z")
                    .addNewCondition().withType("Ready").withStatus(ready ? "True" : "False").endCondition()
                    .addNewContainerStatus().withName("main").withRestartCount(ready ? 0 : 3).endContainerStatus()
                .endStatus()
                .build();
    }

    public static GenericKubernetesResource
    resource(String kind,String name,Map<String,Object> spec)
    {
        return
            new GenericKubernetesResourceBuilder()
                .withApiVersion("postgresql.cnpg.io/v1")
                .withKind(kind)
                .withNewMetadata().withName(name).endMetadata()
                .withAdditionalProperties(Map.of("spec",spec))
                .build();
    }
}

//////////////////////////////////////////////////////////////////////////////
