export
interface FrontEndDescriptorData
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
    application?: string;
    hosts?: Array<string>;
}
