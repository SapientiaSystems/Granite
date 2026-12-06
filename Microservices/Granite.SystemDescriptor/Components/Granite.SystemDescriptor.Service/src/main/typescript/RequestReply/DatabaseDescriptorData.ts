import type { DatabaseAccess } from "./DatabaseAccess";
import type { DatabaseType } from "./DatabaseType";

export
interface DatabaseDescriptorData
{
    name?: string;
    displayName?: string;
    type?: DatabaseType;
    endpoint?: string;
    database?: string;
    access?: DatabaseAccess;
    instances?: number;
    cluster?: string;
    maxConnections?: number;
}
