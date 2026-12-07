//////////////////////////////////////////////////////////////////////////////
// KubernetesPodLogReader.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.application.IPodLogReader;
import granite.systemdescriptor.service.requestreply.PodLogData;
import granite.systemdescriptor.service.requestreply.PodLogLineData;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.ContainerStatus;
import io.fabric8.kubernetes.api.model.Pod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public
class KubernetesPodLogReader
    implements IPodLogReader
{
    public static final int MAX_TAIL_LINES     = 10000;
    public static final int DEFAULT_TAIL_LINES = 500;

    private final KubernetesInventoryReader reader;
    private final PodLogParser              parser;
    private final SystemDescriptorSettings  settings;

    public
    KubernetesPodLogReader(KubernetesInventoryReader r,PodLogParser p,SystemDescriptorSettings s)
    {
        reader   = r;
        parser   = p;
        settings = s;
    }

    @Override
    public PodLogData
    read(String pod,String container,boolean previous,String sinceTime,int tailLines)
    {
        Pod                  found      = reader.findPod(pod).filter(this::isSystemPod)
                                                .orElseThrow(() -> new IllegalArgumentException("Pod " + pod + " is not part of the system"));
        List<String>         containers = containersOf(found);
        String               selected   = container != null && !container.isEmpty() ? container : containers.isEmpty() ? null : containers.get(0);
        int                  lines      = tailLines > 0 ? Math.min(tailLines,MAX_TAIL_LINES) : DEFAULT_TAIL_LINES;
        String               since      = sinceTime != null && !sinceTime.isEmpty() ? sinceTime : null;
        List<PodLogLineData> parsed;

        if (selected == null || !containers.contains(selected))
            throw new IllegalArgumentException("Pod " + pod + " has no container " + container);

        parsed = parser.parse(reader.readLog(pod,selected,previous,since,lines),since);
        return
            new PodLogData()
                .setPod(pod)
                .setContainer(selected)
                .setContainers(containers)
                .setRestarts(restartsOf(found,selected))
                .setPrevious(previous)
                .setLines(parsed)
                .setLastTimestamp(parser.lastTimestamp(parsed,since));
    }

    boolean
    isSystemPod(Pod pod)
    {
        Map<String,String> labels = Optional.ofNullable(pod.getMetadata().getLabels()).orElse(Map.of());
        String             system = labels.get(SystemDescriptorAssembler.SYSTEM_LABEL);

        return
            system != null && (settings.getSystems().contains(system) || settings.getInfraSystems().contains(system)) ||
            labels.containsKey("cnpg.io/cluster");
    }

    static List<String>
    containersOf(Pod pod)
    {
        List<String> names = new ArrayList<>();

        Optional.ofNullable(pod.getSpec().getContainers()).orElse(List.of()).stream().map(Container::getName).forEach(names::add);
        Optional.ofNullable(pod.getSpec().getInitContainers()).orElse(List.of()).stream().map(Container::getName).forEach(names::add);
        return names;
    }

    static int
    restartsOf(Pod pod,String container)
    {
        if (pod.getStatus() == null)
            return 0;

        return
            Stream.concat(
                    Optional.ofNullable(pod.getStatus().getContainerStatuses()).orElse(List.of()).stream(),
                    Optional.ofNullable(pod.getStatus().getInitContainerStatuses()).orElse(List.of()).stream())
                .filter(status -> container.equals(status.getName()))
                .map(ContainerStatus::getRestartCount)
                .filter(count -> count != null)
                .findFirst()
                .orElse(0);
    }
}

//////////////////////////////////////////////////////////////////////////////
