import type { ICompletionStage } from "strata.foundation.core/Concurrent";
import type { DiscoverSystemDescriptorRequest } from "./DiscoverSystemDescriptorRequest";
import type { DiscoverSystemDescriptorReply } from "./DiscoverSystemDescriptorReply";

export
interface ISystemDescriptorCommandService
{
    discoverSystemDescriptor(request: DiscoverSystemDescriptorRequest): ICompletionStage<DiscoverSystemDescriptorReply>;
}
