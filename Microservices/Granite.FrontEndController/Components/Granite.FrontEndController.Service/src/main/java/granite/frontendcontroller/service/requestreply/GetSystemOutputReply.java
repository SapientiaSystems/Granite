//////////////////////////////////////////////////////////////////////////////
// GetSystemOutputReply.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import strata.foundation.core.transfer.ExceptionData;
import strata.frontendcontroller.service.requestreply.GetOutputReply;

import java.time.Instant;
import java.util.UUID;

public
class GetSystemOutputReply
    extends GetOutputReply<SystemOutput>
{
    public
    GetSystemOutputReply()
    {
        super();
    }

    public
    GetSystemOutputReply(GetSystemOutputRequest originatingRequest)
    {
        super(originatingRequest);
    }

    @Override
    public GetSystemOutputReply
    setReplyId(UUID replyId)
    {
        return (GetSystemOutputReply)super.setReplyId(replyId);
    }

    @Override
    public GetSystemOutputReply
    setOriginatingRequestId(UUID requestId)
    {
        return (GetSystemOutputReply)super.setOriginatingRequestId(requestId);
    }

    @Override
    public GetSystemOutputReply
    setTimestamp(Instant timestamp)
    {
        return (GetSystemOutputReply)super.setTimestamp(timestamp);
    }

    @Override
    public GetSystemOutputReply
    setSuccess(boolean success)
    {
        return (GetSystemOutputReply)super.setSuccess(success);
    }

    @Override
    public GetSystemOutputReply
    setSuccessMessage(String successMessage)
    {
        return (GetSystemOutputReply)super.setSuccessMessage(successMessage);
    }

    @Override
    public GetSystemOutputReply
    setFailureMessage(String failureMessage)
    {
        return (GetSystemOutputReply)super.setFailureMessage(failureMessage);
    }

    @Override
    public GetSystemOutputReply
    setException(ExceptionData exception)
    {
        return (GetSystemOutputReply)super.setException(exception);
    }

    @Override
    public GetSystemOutputReply
    setOutput(SystemOutput output)
    {
        return (GetSystemOutputReply)super.setOutput(output);
    }
}

//////////////////////////////////////////////////////////////////////////////
