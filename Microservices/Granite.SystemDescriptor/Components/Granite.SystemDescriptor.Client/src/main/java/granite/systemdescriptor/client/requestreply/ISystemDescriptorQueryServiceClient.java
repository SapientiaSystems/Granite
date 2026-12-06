//////////////////////////////////////////////////////////////////////////////
// ISystemDescriptorQueryServiceClient.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.client.requestreply;

import granite.systemdescriptor.service.requestreply.ISystemDescriptorQueryService;

public
interface ISystemDescriptorQueryServiceClient
    extends ISystemDescriptorQueryService
{
    ISystemDescriptorQueryServiceClient
    setAuthorizationHeader(String accessToken);

    void
    close();
}

//////////////////////////////////////////////////////////////////////////////
