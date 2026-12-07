//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorServiceServerTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.service.requestreply.SystemDescriptorServiceTest;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorCommandService;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.web.context.request.RequestContextHolder;
import strata.server.spring.inject.RequestAttributeMap;

@Tag("CommitStage")
public
class SystemDescriptorServiceServerTest
    extends SystemDescriptorServiceTest
{
    private static ApplicationContext context;

    @BeforeAll
    public static void
    initialize()
    {
        context = new AnnotationConfigApplicationContext(TestConfiguration.class);
    }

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

    @Override
    protected ISystemDescriptorCommandService
    getCommandSubject()
    {
        return context.getBean(ISystemDescriptorCommandService.class);
    }

    @Override
    protected ISystemDescriptorQueryService
    getQuerySubject()
    {
        return context.getBean(ISystemDescriptorQueryService.class);
    }
}

//////////////////////////////////////////////////////////////////////////////
