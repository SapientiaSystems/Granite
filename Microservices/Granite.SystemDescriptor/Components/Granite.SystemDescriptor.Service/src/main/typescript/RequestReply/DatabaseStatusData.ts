import type { ConnectionCountData } from "./ConnectionCountData";
import type { DatabaseInstanceStatusData } from "./DatabaseInstanceStatusData";
import type { DatabaseType } from "./DatabaseType";
import type { ElementState } from "./ElementState";
import type { PoolerStatsData } from "./PoolerStatsData";

export
interface DatabaseStatusData
{
    name?: string;
    type?: DatabaseType;
    state?: ElementState;
    connections?: number;
    maxConnections?: number;
    instances?: Array<DatabaseInstanceStatusData>;
    connectionCounts?: Array<ConnectionCountData>;
    pooler?: PoolerStatsData;
}
