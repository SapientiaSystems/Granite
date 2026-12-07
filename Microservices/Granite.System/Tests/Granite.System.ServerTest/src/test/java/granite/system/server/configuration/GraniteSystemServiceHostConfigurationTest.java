//////////////////////////////////////////////////////////////////////////////
// GraniteSystemServiceHostConfigurationTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.system.server.configuration;

import granite.systemdescriptor.server.application.IPodLogReader;
import granite.systemdescriptor.server.application.ISystemStatusChecker;
import granite.systemdescriptor.server.platform.SystemDescriptorCommandServiceController;
import granite.systemdescriptor.server.platform.SystemDescriptorQueryServiceController;
import granite.systemdescriptor.server.platform.SystemDescriptorSynchronizer;
import granite.systemdescriptor.service.event.ISystemDescriptorEventSender;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorCommandService;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.modelmapper.Module;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.RequestContextHolder;
import strata.outbox.core.repository.IOutboxEventRepository;
import strata.server.spring.inject.RequestAttributeMap;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("CommitStage")
public
class GraniteSystemServiceHostConfigurationTest
{
    @BeforeEach
    public void
    setUp()
    {
        RequestContextHolder.setRequestAttributes(new RequestAttributeMap());
    }

    @AfterEach
    public void
    tearDown()
    {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void
    serviceHostProvidesCommandAndQueryWithoutOverridingBeans()
    {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext())
        {
            context.setAllowBeanDefinitionOverriding(false);
            context.register(SystemTestConfiguration.class);
            context.refresh();

            List.of(
                    SystemDescriptorCommandServiceController.class,
                    SystemDescriptorQueryServiceController.class,
                    ISystemDescriptorCommandService.class,
                    ISystemDescriptorQueryService.class,
                    ISystemDescriptorEventSender.class,
                    IOutboxEventRepository.class,
                    SystemDescriptorSynchronizer.class,
                    ISystemStatusChecker.class,
                    IPodLogReader.class,
                    SecurityFilterChain.class)
                .forEach(type -> assertNotNull(context.getBean(type),type.getName()));
            assertEquals(1,context.getBeansOfType(Module.class).size());
            assertEquals(
                Set.of("SystemDescriptor Command","SystemDescriptor Query"),
                context
                    .getBeansOfType(GroupedOpenApi.class)
                    .values()
                    .stream()
                    .map(GroupedOpenApi::getGroup)
                    .collect(Collectors.toSet()));
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
