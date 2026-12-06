import type { InstanceRole } from "./InstanceRole";

export
interface DatabaseInstanceStatusData
{
    pod?: string;
    role?: InstanceRole;
    ready?: boolean;
    lagMs?: number;
}
