//////////////////////////////////////////////////////////////////////////////
// Granite.FrontEndController.Service
//////////////////////////////////////////////////////////////////////////////

import type { FrontEndOutput }                         from "strata.frontendcontroller.service/RequestReply";
import type { PodLogData,SystemDescriptorData,
              SystemStatusData }                  from "granite.systemdescriptor.service/RequestReply";

export
interface SystemOutput
    extends FrontEndOutput
{
    descriptor?:     SystemDescriptorData | null;
    status?:         SystemStatusData | null;
    canRediscover:   boolean;
    canTailPodLogs?: boolean;
    podLog?:         PodLogData | null;
    generated?:      string | null;
    failureMessages: Array<string>;
}

//////////////////////////////////////////////////////////////////////////////
