import type { ElementState } from "./ElementState";

export
interface PodStatusData
{
    name?: string;
    phase?: string;
    ready?: boolean;
    restarts?: number;
    started?: string;
    node?: string;
    readiness?: ElementState;
}
