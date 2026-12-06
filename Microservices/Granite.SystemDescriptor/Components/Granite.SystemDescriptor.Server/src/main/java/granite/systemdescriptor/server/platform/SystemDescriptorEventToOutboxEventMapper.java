//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorEventToOutboxEventMapper.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import granite.systemdescriptor.service.event.SystemDescriptorEvent;
import strata.outbox.core.repository.OutboxEvent;
import strata.outbox.core.shared.MappingException;
import strata.outbox.core.shared.ObjectMapperProvider;

public
class SystemDescriptorEventToOutboxEventMapper
    implements ISystemDescriptorEventToOutboxEventMapper
{
    private final ObjectMapper mapper;

    public
    SystemDescriptorEventToOutboxEventMapper()
    {
        this.mapper = new ObjectMapperProvider().get();
    }

    @Override
    public OutboxEvent
    map(SystemDescriptorEvent event)
        throws MappingException
    {
        try
        {
            return
                new OutboxEvent()
                    .setSourceType(SystemDescriptorEvent.class.getTypeName())
                    .setSourceId(event.getSourceId().toString())
                    .setEventType(SystemDescriptorEvent.class.getSimpleName())
                    .setEventPayload(mapper.writeValueAsString(event));
        }
        catch (JsonProcessingException e)
        {
            throw new MappingException(e);
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
