//////////////////////////////////////////////////////////////////////////////
// CheckSystemStatusReply.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceReply;
import strata.foundation.core.transfer.ExceptionData;

import java.time.Instant;
import java.util.UUID;

public
class CheckSystemStatusReply
    extends AbstractServiceReply
{
    private SystemDescriptorData descriptor;
    private SystemStatusData     status;

    public
    CheckSystemStatusReply()
    {
        super();
        descriptor = null;
        status     = null;
    }

    public
    CheckSystemStatusReply(CheckSystemStatusRequest originatingRequest)
    {
        super(originatingRequest);
        descriptor = null;
        status     = null;
    }

    @Override
    public CheckSystemStatusReply
    setReplyId(UUID replyId)
    {
        return (CheckSystemStatusReply)super.setReplyId(replyId);
    }

    @Override
    public CheckSystemStatusReply
    setOriginatingRequestId(UUID requestId)
    {
        return (CheckSystemStatusReply)super.setOriginatingRequestId(requestId);
    }

    @Override
    public CheckSystemStatusReply
    setTimestamp(Instant timestamp)
    {
        return (CheckSystemStatusReply)super.setTimestamp(timestamp);
    }

    @Override
    public CheckSystemStatusReply
    setSuccess(boolean success)
    {
        return (CheckSystemStatusReply)super.setSuccess(success);
    }

    @Override
    public CheckSystemStatusReply
    setSuccessMessage(String successMessage)
    {
        return (CheckSystemStatusReply)super.setSuccessMessage(successMessage);
    }

    @Override
    public CheckSystemStatusReply
    setFailureMessage(String failureMessage)
    {
        return (CheckSystemStatusReply)super.setFailureMessage(failureMessage);
    }

    @Override
    public CheckSystemStatusReply
    setException(ExceptionData exception)
    {
        return (CheckSystemStatusReply)super.setException(exception);
    }

    public CheckSystemStatusReply
    setDescriptor(SystemDescriptorData value)
    {
        descriptor = value;
        return this;
    }

    public CheckSystemStatusReply
    setStatus(SystemStatusData value)
    {
        status = value;
        return this;
    }

    public SystemDescriptorData
    getDescriptor() { return descriptor; }

    public SystemStatusData
    getStatus() { return status; }
}

//////////////////////////////////////////////////////////////////////////////
