import type { DatabaseDescriptorData } from "./DatabaseDescriptorData";
import type { FrontEndDescriptorData } from "./FrontEndDescriptorData";
import type { ServiceDescriptorData } from "./ServiceDescriptorData";

export
interface SystemDescriptorData
{
    systemDescriptorId?: number;
    systemKey?: string;
    environment?: string;
    discovered?: string;
    kubernetes?: boolean;
    version?: number;
    frontends?: Array<FrontEndDescriptorData>;
    services?: Array<ServiceDescriptorData>;
    databases?: Array<DatabaseDescriptorData>;
}
