//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorCommandServiceController.java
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
@RequestMapping("/systemdescriptor-command-service")
@EnableTransactionManagement
public
class SystemDescriptorCommandServiceController
{
    private final ISystemDescriptorCommandService implementation;
    private final Logger                          logger;

    @Inject
    public
    SystemDescriptorCommandServiceController(ISystemDescriptorCommandService imp)
    {
        implementation = imp;
        logger         = LogManager.getLogger(SystemDescriptorCommandServiceController.class);
    }

    @PostMapping(value = "/discover-system-descriptor",produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody CompletionStage<DiscoverSystemDescriptorReply>
    discoverSystemDescriptor(@RequestBody DiscoverSystemDescriptorRequest request)
    {
        logger.info("delegating discoverSystemDescriptor to implementation service");
        return implementation.discoverSystemDescriptor(request);
    }
}

//////////////////////////////////////////////////////////////////////////////
