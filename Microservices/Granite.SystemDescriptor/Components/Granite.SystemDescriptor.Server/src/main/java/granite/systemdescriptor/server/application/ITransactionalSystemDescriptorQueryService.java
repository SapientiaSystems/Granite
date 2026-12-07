//////////////////////////////////////////////////////////////////////////////
// ITransactionalSystemDescriptorQueryService.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.service.requestreply.ISystemDescriptorQueryService;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public
interface ITransactionalSystemDescriptorQueryService
    extends ISystemDescriptorQueryService {}

//////////////////////////////////////////////////////////////////////////////
