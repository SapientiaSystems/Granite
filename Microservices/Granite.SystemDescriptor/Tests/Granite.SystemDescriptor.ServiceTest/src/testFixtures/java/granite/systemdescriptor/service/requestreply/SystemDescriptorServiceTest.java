//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorServiceTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("IntegrationStage")
public abstract
class SystemDescriptorServiceTest
{
    @Test
    public void
    testDiscoverSystemDescriptor()
    {
        DiscoverSystemDescriptorReply reply = discover();

        Assertions.assertTrue(reply.isSuccess(),reply.getFailureMessage());
        Assertions.assertNotNull(reply.getDescriptor());
        Assertions.assertNotNull(reply.getDescriptor().getSystemDescriptorId());
        Assertions.assertNotNull(reply.getDescriptor().getSystemKey());
        Assertions.assertNotNull(reply.getDescriptor().getDiscovered());
    }

    @Test
    public void
    testRediscoverUnchangedSystem()
    {
        discover();

        DiscoverSystemDescriptorReply reply = discover();

        Assertions.assertTrue(reply.isSuccess(),reply.getFailureMessage());
        Assertions.assertFalse(reply.isChanged());
    }

    @Test
    public void
    testGetSystemDescriptor()
    {
        DiscoverSystemDescriptorReply discovered = discover();
        GetSystemDescriptorReply      reply      =
            getQuerySubject()
                .getSystemDescriptor(new GetSystemDescriptorRequest())
                .toCompletableFuture()
                .join();

        Assertions.assertTrue(reply.isSuccess(),reply.getFailureMessage());
        Assertions.assertEquals(discovered.getDescriptor().getSystemKey(),reply.getDescriptor().getSystemKey());
    }

    @Test
    public void
    testCheckSystemStatus()
    {
        discover();

        CheckSystemStatusReply reply =
            getQuerySubject()
                .checkSystemStatus(new CheckSystemStatusRequest())
                .toCompletableFuture()
                .join();

        Assertions.assertTrue(reply.isSuccess(),reply.getFailureMessage());
        Assertions.assertNotNull(reply.getDescriptor());
        Assertions.assertNotNull(reply.getStatus());
        Assertions.assertNotNull(reply.getStatus().getChecked());
        Assertions.assertNotNull(reply.getStatus().getState());
    }

    protected abstract ISystemDescriptorCommandService
    getCommandSubject();

    protected abstract ISystemDescriptorQueryService
    getQuerySubject();

    protected DiscoverSystemDescriptorReply
    discover()
    {
        return
            getCommandSubject()
                .discoverSystemDescriptor(new DiscoverSystemDescriptorRequest())
                .toCompletableFuture()
                .join();
    }
}

//////////////////////////////////////////////////////////////////////////////
