//////////////////////////////////////////////////////////////////////////////
// DiscoverSystemDescriptorReply.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.service.requestreply;

import strata.foundation.core.transfer.AbstractServiceReply;
import strata.foundation.core.transfer.ExceptionData;

import java.time.Instant;
import java.util.UUID;

public
class DiscoverSystemDescriptorReply
    extends AbstractServiceReply
{
    private SystemDescriptorData descriptor;
    private boolean              changed;

    public
    DiscoverSystemDescriptorReply()
    {
        super();
        descriptor = null;
        changed    = false;
    }

    public
    DiscoverSystemDescriptorReply(DiscoverSystemDescriptorRequest originatingRequest)
    {
        super(originatingRequest);
        descriptor = null;
        changed    = false;
    }

    @Override
    public DiscoverSystemDescriptorReply
    setReplyId(UUID replyId)
    {
        return (DiscoverSystemDescriptorReply)super.setReplyId(replyId);
    }

    @Override
    public DiscoverSystemDescriptorReply
    setOriginatingRequestId(UUID requestId)
    {
        return (DiscoverSystemDescriptorReply)super.setOriginatingRequestId(requestId);
    }

    @Override
    public DiscoverSystemDescriptorReply
    setTimestamp(Instant timestamp)
    {
        return (DiscoverSystemDescriptorReply)super.setTimestamp(timestamp);
    }

    @Override
    public DiscoverSystemDescriptorReply
    setSuccess(boolean success)
    {
        return (DiscoverSystemDescriptorReply)super.setSuccess(success);
    }

    @Override
    public DiscoverSystemDescriptorReply
    setSuccessMessage(String successMessage)
    {
        return (DiscoverSystemDescriptorReply)super.setSuccessMessage(successMessage);
    }

    @Override
    public DiscoverSystemDescriptorReply
    setFailureMessage(String failureMessage)
    {
        return (DiscoverSystemDescriptorReply)super.setFailureMessage(failureMessage);
    }

    @Override
    public DiscoverSystemDescriptorReply
    setException(ExceptionData exception)
    {
        return (DiscoverSystemDescriptorReply)super.setException(exception);
    }

    public DiscoverSystemDescriptorReply
    setDescriptor(SystemDescriptorData value)
    {
        descriptor = value;
        return this;
    }

    public DiscoverSystemDescriptorReply
    setChanged(boolean value)
    {
        changed = value;
        return this;
    }

    public SystemDescriptorData
    getDescriptor() { return descriptor; }

    public boolean
    isChanged() { return changed; }
}

//////////////////////////////////////////////////////////////////////////////
