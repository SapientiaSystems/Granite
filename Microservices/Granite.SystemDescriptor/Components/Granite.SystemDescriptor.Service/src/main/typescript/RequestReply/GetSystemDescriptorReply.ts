import type { AbstractServiceReply } from "strata.foundation.core/Transfer";
import type { SystemDescriptorData } from "./SystemDescriptorData";

export
interface GetSystemDescriptorReply
    extends AbstractServiceReply
{
    descriptor?: SystemDescriptorData;
}
