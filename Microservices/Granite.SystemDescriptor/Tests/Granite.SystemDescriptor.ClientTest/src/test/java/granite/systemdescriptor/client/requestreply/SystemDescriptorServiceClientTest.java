//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorServiceClientTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.client.requestreply;

import granite.systemdescriptor.service.requestreply.SystemDescriptorServiceTest;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorCommandService;
import granite.systemdescriptor.service.requestreply.ISystemDescriptorQueryService;
import jakarta.ws.rs.client.ClientBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

@Tag("IntegrationStage")
public
class SystemDescriptorServiceClientTest
    extends SystemDescriptorServiceTest
{
    private ISystemDescriptorCommandServiceClient commandSubject;
    private ISystemDescriptorQueryServiceClient   querySubject;

    @BeforeEach
    public void
    setUp()
    {
        commandSubject = new SystemDescriptorCommandServiceClient(ClientBuilder.newBuilder(),"https://localhost:8105");
        querySubject   = new SystemDescriptorQueryServiceClient(ClientBuilder.newBuilder(),"https://localhost:8106");
    }

    @AfterEach
    public void
    tearDown()
    {
        commandSubject.close();
        querySubject.close();
    }

    @Override
    protected ISystemDescriptorCommandService
    getCommandSubject() { return commandSubject; }

    @Override
    protected ISystemDescriptorQueryService
    getQuerySubject() { return querySubject; }
}

//////////////////////////////////////////////////////////////////////////////
