import type { DatabaseStatusData } from "./DatabaseStatusData";
import type { ElementState } from "./ElementState";
import type { WorkloadStatusData } from "./WorkloadStatusData";

export
interface SystemStatusData
{
    checked?: string;
    kubernetesAvailable?: boolean;
    descriptorVersion?: number;
    state?: ElementState;
    appeared?: Array<string>;
    disappeared?: Array<string>;
    frontends?: Array<WorkloadStatusData>;
    services?: Array<WorkloadStatusData>;
    databases?: Array<DatabaseStatusData>;
}
