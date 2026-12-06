import type { AbstractServiceReply } from "strata.foundation.core/Transfer";
import type { SystemDescriptorData } from "./SystemDescriptorData";
import type { SystemStatusData } from "./SystemStatusData";

export
interface CheckSystemStatusReply
    extends AbstractServiceReply
{
    descriptor?: SystemDescriptorData;
    status?: SystemStatusData;
}
