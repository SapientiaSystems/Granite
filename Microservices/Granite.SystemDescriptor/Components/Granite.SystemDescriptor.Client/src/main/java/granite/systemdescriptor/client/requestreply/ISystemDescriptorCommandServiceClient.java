//////////////////////////////////////////////////////////////////////////////
// ISystemDescriptorCommandServiceClient.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.client.requestreply;

import granite.systemdescriptor.service.requestreply.ISystemDescriptorCommandService;

public
interface ISystemDescriptorCommandServiceClient
    extends ISystemDescriptorCommandService
{
    ISystemDescriptorCommandServiceClient
    setAuthorizationHeader(String accessToken);

    void
    close();
}

//////////////////////////////////////////////////////////////////////////////
