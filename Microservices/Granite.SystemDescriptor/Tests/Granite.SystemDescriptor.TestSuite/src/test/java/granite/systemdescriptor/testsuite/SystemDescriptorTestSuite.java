//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorTestSuite.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.testsuite;

import org.junit.platform.suite.api.IncludeTags;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

@Suite
@IncludeTags({"CommitStage","IntegrationStage"})
@SelectPackages(
    {
        "granite.systemdescriptor.service.requestreply",
        "granite.systemdescriptor.server.application",
        "granite.systemdescriptor.server.domain",
        "granite.systemdescriptor.server.platform",
        "granite.systemdescriptor.client.requestreply"
    })
public
class SystemDescriptorTestSuite
{
}

//////////////////////////////////////////////////////////////////////////////
