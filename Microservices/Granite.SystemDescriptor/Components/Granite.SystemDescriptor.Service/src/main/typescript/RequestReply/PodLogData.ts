import type { PodLogLineData } from "./PodLogLineData";

export
interface PodLogData
{
    pod?: string;
    container?: string;
    containers?: Array<string>;
    restarts?: number;
    previous?: boolean;
    lines?: Array<PodLogLineData>;
    lastTimestamp?: string;
}
