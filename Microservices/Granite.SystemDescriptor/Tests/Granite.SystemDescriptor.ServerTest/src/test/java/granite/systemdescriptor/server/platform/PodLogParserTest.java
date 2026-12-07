//////////////////////////////////////////////////////////////////////////////
// PodLogParserTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.service.requestreply.PodLogLineData;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodBuilder;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class PodLogParserTest
{
    private static final String LOG =
        "2026-12-06T22:41:03.112345678Z INFO Tomcat started on port 8102\n" +
        "2026-12-06T22:41:03.512000000Z WARN pool starvation\r\n" +
        "\tat granite.Example.run(Example.java:12)\n" +
        "2026-12-06T22:41:04.000000001Z INFO read 23 pods\n";

    @Test
    public void
    testSplitsTimestampsFromText()
    {
        PodLogParser         parser = new PodLogParser();
        List<PodLogLineData> lines  = parser.parse(LOG,null);

        assertEquals(4,lines.size());
        assertEquals("2026-12-06T22:41:03.112345678Z",lines.get(0).getTimestamp());
        assertEquals("INFO Tomcat started on port 8102",lines.get(0).getText());
        assertEquals("WARN pool starvation",lines.get(1).getText());
        assertNull(lines.get(2).getTimestamp());
        assertEquals("\tat granite.Example.run(Example.java:12)",lines.get(2).getText());
        assertEquals("2026-12-06T22:41:04.000000001Z",parser.lastTimestamp(lines,null));
    }

    @Test
    public void
    testDropsLinesAtOrBeforeTheLastTimestamp()
    {
        PodLogParser         parser = new PodLogParser();
        List<PodLogLineData> lines  = parser.parse(LOG,"2026-12-06T22:41:03.512000000Z");

        assertEquals(2,lines.size());
        assertEquals("read 23 pods",lines.get(1).getText().substring(5));
    }

    @Test
    public void
    testKeepsTheSinceTimeWhenNothingIsNew()
    {
        PodLogParser parser = new PodLogParser();

        assertTrue(parser.parse("",null).isEmpty());
        assertEquals("2026-12-06T22:41:04Z",parser.lastTimestamp(List.of(),"2026-12-06T22:41:04Z"));
    }

    @Test
    public void
    testAcceptsOnlySystemPods()
    {
        KubernetesPodLogReader reader = reader(new SystemDescriptorSettings());

        assertTrue(reader.isSystemPod(pod(Map.of("system","granite"))));
        assertTrue(reader.isSystemPod(pod(Map.of("system","granite-infra"))));
        assertTrue(reader.isSystemPod(pod(Map.of("cnpg.io/cluster","granite-db"))));
        assertFalse(reader.isSystemPod(pod(Map.of("app","other"))));
        assertFalse(reader.isSystemPod(pod(Map.of("system","poplar"))));
    }

    @Test
    public void
    testAcceptsTheConfiguredSystems()
    {
        KubernetesPodLogReader reader = reader(new SystemDescriptorSettings().setSystems(List.of("poplar","granite")));

        assertTrue(reader.isSystemPod(pod(Map.of("system","poplar"))));
        assertTrue(reader.isSystemPod(pod(Map.of("system","poplar-infra"))));
        assertTrue(reader.isSystemPod(pod(Map.of("system","granite"))));
        assertFalse(reader.isSystemPod(pod(Map.of("system","other"))));
    }

    @Test
    public void
    testInfraSystemsOverrideReplacesTheDerivedOnes()
    {
        KubernetesPodLogReader reader =
            reader(new SystemDescriptorSettings().setSystems(List.of("poplar")).setInfraSystems(List.of("shared-infra")));

        assertTrue(reader.isSystemPod(pod(Map.of("system","shared-infra"))));
        assertFalse(reader.isSystemPod(pod(Map.of("system","poplar-infra"))));
    }

    @Test
    public void
    testListsContainersAndRestarts()
    {
        Pod pod =
            new PodBuilder()
                .withNewMetadata().withName("granite-db-1").endMetadata()
                .withNewSpec()
                    .addNewContainer().withName("postgres").endContainer()
                    .addNewInitContainer().withName("bootstrap-controller").endInitContainer()
                .endSpec()
                .withNewStatus()
                    .addNewContainerStatus().withName("postgres").withRestartCount(2).endContainerStatus()
                .endStatus()
                .build();

        assertEquals(List.of("postgres","bootstrap-controller"),KubernetesPodLogReader.containersOf(pod));
        assertEquals(2,KubernetesPodLogReader.restartsOf(pod,"postgres"));
        assertEquals(0,KubernetesPodLogReader.restartsOf(pod,"bootstrap-controller"));
    }

    private static KubernetesPodLogReader
    reader(SystemDescriptorSettings settings)
    {
        return new KubernetesPodLogReader(null,new PodLogParser(),settings);
    }

    private static Pod
    pod(Map<String,String> labels)
    {
        return new PodBuilder().withNewMetadata().withName("p").withLabels(labels).endMetadata().build();
    }
}

//////////////////////////////////////////////////////////////////////////////
