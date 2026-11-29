import {AbstractServiceRequest} from "strata.foundation.core/Transfer";

export
interface VerifyLoginCodeRequest
    extends AbstractServiceRequest
{
    transactionId?: string;
    code?: string;
    deviceId?: string;
}
