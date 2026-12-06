import type { ICompletionStage } from "strata.foundation.core/Concurrent";
import type { GetSystemDescriptorRequest } from "./GetSystemDescriptorRequest";
import type { GetSystemDescriptorReply } from "./GetSystemDescriptorReply";
import type { CheckSystemStatusRequest } from "./CheckSystemStatusRequest";
import type { CheckSystemStatusReply } from "./CheckSystemStatusReply";
import type { GetPodLogRequest } from "./GetPodLogRequest";
import type { GetPodLogReply } from "./GetPodLogReply";

export
interface ISystemDescriptorQueryService
{
    getSystemDescriptor(request: GetSystemDescriptorRequest): ICompletionStage<GetSystemDescriptorReply>;

    checkSystemStatus(request: CheckSystemStatusRequest): ICompletionStage<CheckSystemStatusReply>;

    getPodLog(request: GetPodLogRequest): ICompletionStage<GetPodLogReply>;
}
