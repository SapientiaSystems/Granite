import type { AbstractServiceReply } from "strata.foundation.core/Transfer";
import type { SystemDescriptorData } from "./SystemDescriptorData";

export
interface DiscoverSystemDescriptorReply
    extends AbstractServiceReply
{
    descriptor?: SystemDescriptorData;
    changed?: boolean;
}
