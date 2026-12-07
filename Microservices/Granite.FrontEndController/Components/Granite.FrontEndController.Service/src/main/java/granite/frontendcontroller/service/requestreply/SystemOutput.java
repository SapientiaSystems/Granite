//////////////////////////////////////////////////////////////////////////////
// SystemOutput.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.service.requestreply;

import granite.systemdescriptor.service.requestreply.PodLogData;
import granite.systemdescriptor.service.requestreply.SystemDescriptorData;
import granite.systemdescriptor.service.requestreply.SystemStatusData;
import strata.frontendcontroller.service.requestreply.FrontEndOutput;

import java.util.ArrayList;
import java.util.List;

public
class SystemOutput
    extends FrontEndOutput
{
    private SystemDescriptorData descriptor;
    private SystemStatusData     status;
    private boolean              canRediscover;
    private boolean              canTailPodLogs;
    private PodLogData           podLog;
    private String               generated;
    private List<String>         failureMessages;

    public
    SystemOutput()
    {
        super();
        descriptor      = null;
        status          = null;
        canRediscover   = false;
        canTailPodLogs  = false;
        podLog          = null;
        generated       = null;
        failureMessages = new ArrayList<>();
    }

    @Override
    public SystemOutput
    setUserId(Long id)
    {
        return (SystemOutput)super.setUserId(id);
    }

    @Override
    public SystemOutput
    setSource(String src)
    {
        return (SystemOutput)super.setSource(src);
    }

    @Override
    public SystemOutput
    setDestination(String dest)
    {
        return (SystemOutput)super.setDestination(dest);
    }

    @Override
    public SystemOutput
    setCommand(String cmd)
    {
        return (SystemOutput)super.setCommand(cmd);
    }

    public SystemOutput
    setDescriptor(SystemDescriptorData value)
    {
        descriptor = value;
        return this;
    }

    public SystemOutput
    setStatus(SystemStatusData value)
    {
        status = value;
        return this;
    }

    public SystemOutput
    setCanRediscover(boolean value)
    {
        canRediscover = value;
        return this;
    }

    public SystemOutput
    setCanTailPodLogs(boolean value)
    {
        canTailPodLogs = value;
        return this;
    }

    public SystemOutput
    setPodLog(PodLogData value)
    {
        podLog = value;
        return this;
    }

    public SystemOutput
    setGenerated(String value)
    {
        generated = value;
        return this;
    }

    public SystemOutput
    setFailureMessages(List<String> value)
    {
        failureMessages = value;
        return this;
    }

    public SystemDescriptorData
    getDescriptor() { return descriptor; }

    public SystemStatusData
    getStatus() { return status; }

    public boolean
    isCanRediscover() { return canRediscover; }

    public boolean
    isCanTailPodLogs() { return canTailPodLogs; }

    public PodLogData
    getPodLog() { return podLog; }

    public String
    getGenerated() { return generated; }

    public List<String>
    getFailureMessages() { return failureMessages; }
}

//////////////////////////////////////////////////////////////////////////////
