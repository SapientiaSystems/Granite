//////////////////////////////////////////////////////////////////////////////
// HandleSystemInputReply.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import strata.foundation.core.transfer.ExceptionData;
import strata.frontendcontroller.service.requestreply.HandleInputReply;

import java.time.Instant;
import java.util.UUID;

public
class HandleSystemInputReply
    extends HandleInputReply<SystemInput,SystemOutput>
{
    public
    HandleSystemInputReply()
    {
        super();
    }

    public
    HandleSystemInputReply(HandleSystemInputRequest originatingRequest)
    {
        super(originatingRequest);
    }

    @Override
    public HandleSystemInputReply
    setReplyId(UUID replyId)
    {
        return (HandleSystemInputReply)super.setReplyId(replyId);
    }

    @Override
    public HandleSystemInputReply
    setOriginatingRequestId(UUID requestId)
    {
        return (HandleSystemInputReply)super.setOriginatingRequestId(requestId);
    }

    @Override
    public HandleSystemInputReply
    setTimestamp(Instant timestamp)
    {
        return (HandleSystemInputReply)super.setTimestamp(timestamp);
    }

    @Override
    public HandleSystemInputReply
    setSuccess(boolean success)
    {
        return (HandleSystemInputReply)super.setSuccess(success);
    }

    @Override
    public HandleSystemInputReply
    setSuccessMessage(String successMessage)
    {
        return (HandleSystemInputReply)super.setSuccessMessage(successMessage);
    }

    @Override
    public HandleSystemInputReply
    setFailureMessage(String failureMessage)
    {
        return (HandleSystemInputReply)super.setFailureMessage(failureMessage);
    }

    @Override
    public HandleSystemInputReply
    setException(ExceptionData exception)
    {
        return (HandleSystemInputReply)super.setException(exception);
    }

    @Override
    public HandleSystemInputReply
    setInput(SystemInput input)
    {
        return (HandleSystemInputReply)super.setInput(input);
    }

    @Override
    public HandleSystemInputReply
    setOutput(SystemOutput output)
    {
        return (HandleSystemInputReply)super.setOutput(output);
    }
}

//////////////////////////////////////////////////////////////////////////////
