import {AbstractServiceRequest} from "strata.foundation.core/Transfer";

export
interface MergeSessionValuesRequest
    extends AbstractServiceRequest
{
    sessionId: number;
    values: Record<string,unknown>;
}
