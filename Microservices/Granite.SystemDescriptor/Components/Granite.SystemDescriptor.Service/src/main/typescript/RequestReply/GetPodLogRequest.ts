import type { AbstractServiceRequest } from "strata.foundation.core/Transfer";

export
interface GetPodLogRequest
    extends AbstractServiceRequest
{
    pod?: string;
    container?: string;
    previous?: boolean;
    sinceTime?: string;
    tailLines?: number;
}
