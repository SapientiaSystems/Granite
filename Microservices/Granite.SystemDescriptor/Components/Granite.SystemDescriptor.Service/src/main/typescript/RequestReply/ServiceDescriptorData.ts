import type { ServiceRole } from "./ServiceRole";

export
interface ServiceDescriptorData
{
    name?: string;
    displayName?: string;
    deployment?: string;
    image?: string;
    minReplicas?: number;
    maxReplicas?: number;
    selector?: Record<string,string>;
    healthPath?: string;
    port?: number;
    scheme?: string;
    role?: ServiceRole;
    hostedServices?: Array<string>;
    grouped?: boolean;
}
