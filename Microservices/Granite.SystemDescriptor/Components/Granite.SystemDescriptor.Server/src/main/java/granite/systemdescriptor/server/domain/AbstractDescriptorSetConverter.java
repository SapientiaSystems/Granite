//////////////////////////////////////////////////////////////////////////////
// AbstractDescriptorSetConverter.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.domain;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.PersistenceException;

import java.util.Set;
import java.util.TreeSet;

public abstract
class AbstractDescriptorSetConverter<T extends Comparable<T>>
    implements AttributeConverter<Set<T>,String>
{
    private final ObjectMapper   mapper;
    private final CollectionType type;

    protected
    AbstractDescriptorSetConverter(Class<T> elementType)
    {
        mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,false);
        type   = mapper.getTypeFactory().constructCollectionType(TreeSet.class,elementType);
    }

    @Override
    public String
    convertToDatabaseColumn(Set<T> attribute)
    {
        try
        {
            return mapper.writeValueAsString(attribute == null ? new TreeSet<T>() : attribute);
        }
        catch (Exception e)
        {
            throw new PersistenceException("Unable to serialize descriptors",e);
        }
    }

    @Override
    public Set<T>
    convertToEntityAttribute(String dbData)
    {
        if (dbData == null || dbData.isBlank())
            return new TreeSet<>();

        try
        {
            return mapper.readValue(dbData,type);
        }
        catch (Exception e)
        {
            throw new PersistenceException("Unable to deserialize descriptors",e);
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
