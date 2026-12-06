import type { AbstractServiceReply } from "strata.foundation.core/Transfer";
import type { PodLogData } from "./PodLogData";

export
interface GetPodLogReply
    extends AbstractServiceReply
{
    log?: PodLogData;
}
