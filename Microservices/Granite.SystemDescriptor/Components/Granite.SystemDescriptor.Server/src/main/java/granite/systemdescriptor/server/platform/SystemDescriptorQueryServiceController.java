//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorQueryServiceController.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.service.requestreply.*;
import jakarta.inject.Inject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletionStage;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/systemdescriptor-query-service")
@EnableTransactionManagement
public
class SystemDescriptorQueryServiceController
{
    private final ISystemDescriptorQueryService implementation;
    private final Logger                        logger;

    @Inject
    public
    SystemDescriptorQueryServiceController(ISystemDescriptorQueryService imp)
    {
        implementation = imp;
        logger         = LogManager.getLogger(SystemDescriptorQueryServiceController.class);
    }

    @PostMapping(value = "/get-system-descriptor",produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody CompletionStage<GetSystemDescriptorReply>
    getSystemDescriptor(@RequestBody GetSystemDescriptorRequest request)
    {
        logger.info("delegating getSystemDescriptor to implementation service");
        return implementation.getSystemDescriptor(request);
    }

    @PostMapping(value = "/check-system-status",produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody CompletionStage<CheckSystemStatusReply>
    checkSystemStatus(@RequestBody CheckSystemStatusRequest request)
    {
        logger.info("delegating checkSystemStatus to implementation service");
        return implementation.checkSystemStatus(request);
    }

    @PostMapping(value = "/get-pod-log",produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody CompletionStage<GetPodLogReply>
    getPodLog(@RequestBody GetPodLogRequest request)
    {
        logger.info("delegating getPodLog to implementation service");
        return implementation.getPodLog(request);
    }
}

//////////////////////////////////////////////////////////////////////////////
