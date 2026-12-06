import type { ElementState } from "./ElementState";
import type { PodStatusData } from "./PodStatusData";

export
interface WorkloadStatusData
{
    name?: string;
    state?: ElementState;
    minReplicas?: number;
    maxReplicas?: number;
    desired?: number;
    current?: number;
    ready?: number;
    pods?: Array<PodStatusData>;
}
