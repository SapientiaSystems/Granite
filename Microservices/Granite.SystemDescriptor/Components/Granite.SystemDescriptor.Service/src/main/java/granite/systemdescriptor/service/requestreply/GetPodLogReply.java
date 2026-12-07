//////////////////////////////////////////////////////////////////////////////
// GetPodLogReply.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceReply;
import strata.foundation.core.transfer.ExceptionData;

import java.time.Instant;
import java.util.UUID;

public
class GetPodLogReply
    extends AbstractServiceReply
{
    private PodLogData log;

    public
    GetPodLogReply()
    {
        super();
        log = null;
    }

    public
    GetPodLogReply(GetPodLogRequest originatingRequest)
    {
        super(originatingRequest);
        log = null;
    }

    @Override
    public GetPodLogReply
    setReplyId(UUID replyId)
    {
        return (GetPodLogReply)super.setReplyId(replyId);
    }

    @Override
    public GetPodLogReply
    setOriginatingRequestId(UUID requestId)
    {
        return (GetPodLogReply)super.setOriginatingRequestId(requestId);
    }

    @Override
    public GetPodLogReply
    setTimestamp(Instant timestamp)
    {
        return (GetPodLogReply)super.setTimestamp(timestamp);
    }

    @Override
    public GetPodLogReply
    setSuccess(boolean success)
    {
        return (GetPodLogReply)super.setSuccess(success);
    }

    @Override
    public GetPodLogReply
    setSuccessMessage(String successMessage)
    {
        return (GetPodLogReply)super.setSuccessMessage(successMessage);
    }

    @Override
    public GetPodLogReply
    setFailureMessage(String failureMessage)
    {
        return (GetPodLogReply)super.setFailureMessage(failureMessage);
    }

    @Override
    public GetPodLogReply
    setException(ExceptionData exception)
    {
        return (GetPodLogReply)super.setException(exception);
    }

    public GetPodLogReply
    setLog(PodLogData value)
    {
        log = value;
        return this;
    }

    public PodLogData
    getLog() { return log; }
}

//////////////////////////////////////////////////////////////////////////////
