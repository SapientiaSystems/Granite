//////////////////////////////////////////////////////////////////////////////
// ISystemDescriptorQueryService.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import java.util.concurrent.CompletionStage;

public
interface ISystemDescriptorQueryService
{
    CompletionStage<GetSystemDescriptorReply>
    getSystemDescriptor(GetSystemDescriptorRequest request);

    CompletionStage<CheckSystemStatusReply>
    checkSystemStatus(CheckSystemStatusRequest request);

    CompletionStage<GetPodLogReply>
    getPodLog(GetPodLogRequest request);
}

//////////////////////////////////////////////////////////////////////////////
