//////////////////////////////////////////////////////////////////////////////
// GetSystemDescriptorReply.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceReply;
import strata.foundation.core.transfer.ExceptionData;

import java.time.Instant;
import java.util.UUID;

public
class GetSystemDescriptorReply
    extends AbstractServiceReply
{
    private SystemDescriptorData descriptor;

    public
    GetSystemDescriptorReply()
    {
        super();
        descriptor = null;
    }

    public
    GetSystemDescriptorReply(GetSystemDescriptorRequest originatingRequest)
    {
        super(originatingRequest);
        descriptor = null;
    }

    @Override
    public GetSystemDescriptorReply
    setReplyId(UUID replyId)
    {
        return (GetSystemDescriptorReply)super.setReplyId(replyId);
    }

    @Override
    public GetSystemDescriptorReply
    setOriginatingRequestId(UUID requestId)
    {
        return (GetSystemDescriptorReply)super.setOriginatingRequestId(requestId);
    }

    @Override
    public GetSystemDescriptorReply
    setTimestamp(Instant timestamp)
    {
        return (GetSystemDescriptorReply)super.setTimestamp(timestamp);
    }

    @Override
    public GetSystemDescriptorReply
    setSuccess(boolean success)
    {
        return (GetSystemDescriptorReply)super.setSuccess(success);
    }

    @Override
    public GetSystemDescriptorReply
    setSuccessMessage(String successMessage)
    {
        return (GetSystemDescriptorReply)super.setSuccessMessage(successMessage);
    }

    @Override
    public GetSystemDescriptorReply
    setFailureMessage(String failureMessage)
    {
        return (GetSystemDescriptorReply)super.setFailureMessage(failureMessage);
    }

    @Override
    public GetSystemDescriptorReply
    setException(ExceptionData exception)
    {
        return (GetSystemDescriptorReply)super.setException(exception);
    }

    public GetSystemDescriptorReply
    setDescriptor(SystemDescriptorData value)
    {
        descriptor = value;
        return this;
    }

    public SystemDescriptorData
    getDescriptor() { return descriptor; }
}

//////////////////////////////////////////////////////////////////////////////
