//////////////////////////////////////////////////////////////////////////////
// ITransactionalSystemDescriptorCommandService.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.service.requestreply.ISystemDescriptorCommandService;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public
interface ITransactionalSystemDescriptorCommandService
    extends ISystemDescriptorCommandService {}

//////////////////////////////////////////////////////////////////////////////
