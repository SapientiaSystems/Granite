//////////////////////////////////////////////////////////////////////////////
// MergeSessionValuesReply.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceReply;
import strata.foundation.core.transfer.ExceptionData;

import java.time.Instant;
import java.util.UUID;

public
class MergeSessionValuesReply
    extends AbstractServiceReply
{
    public
    MergeSessionValuesReply()
    {
        super();
    }

    public
    MergeSessionValuesReply(MergeSessionValuesRequest originatingRequest)
    {
        super(originatingRequest);
    }

    @Override
    public MergeSessionValuesReply
    setReplyId(UUID replyId)
    {
        return (MergeSessionValuesReply)super.setReplyId(replyId);
    }

    @Override
    public MergeSessionValuesReply
    setOriginatingRequestId(UUID requestId)
    {
        return (MergeSessionValuesReply)super.setOriginatingRequestId(requestId);
    }

    @Override
    public MergeSessionValuesReply
    setTimestamp(Instant timestamp)
    {
        return (MergeSessionValuesReply)super.setTimestamp(timestamp);
    }

    @Override
    public MergeSessionValuesReply
    setSuccess(boolean success)
    {
        return (MergeSessionValuesReply)super.setSuccess(success);
    }

    @Override
    public MergeSessionValuesReply
    setSuccessMessage(String successMessage)
    {
        return (MergeSessionValuesReply)super.setSuccessMessage(successMessage);
    }

    @Override
    public MergeSessionValuesReply
    setFailureMessage(String failureMessage)
    {
        return (MergeSessionValuesReply)super.setFailureMessage(failureMessage);
    }

    @Override
    public MergeSessionValuesReply
    setException(ExceptionData exception)
    {
        return (MergeSessionValuesReply)super.setException(exception);
    }
}

//////////////////////////////////////////////////////////////////////////////
