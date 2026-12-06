//////////////////////////////////////////////////////////////////////////////
// PreferenceDefinition.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.application;

import java.util.List;
import java.util.Objects;

public
class PreferenceDefinition
{
    public static final int DEFAULT_MAX_LENGTH = 1024;

    private final String         key;
    private final PreferenceType type;
    private final Object         defaultValue;
    private final List<Object>   allowedValues;
    private final int            maxLength;
    private final Double         minimum;
    private final Double         maximum;

    public
    PreferenceDefinition(String key,PreferenceType type,Object defaultValue,List<Object> allowedValues)
    {
        this(key,type,defaultValue,allowedValues,DEFAULT_MAX_LENGTH);
    }

    public
    PreferenceDefinition(String key,PreferenceType type,Object defaultValue,List<Object> allowedValues,int maxLength)
    {
        this(key,type,defaultValue,allowedValues,maxLength,null,null);
    }

    public
    PreferenceDefinition(String key,PreferenceType type,Object defaultValue,List<Object> allowedValues,int maxLength,Number minimum,Number maximum)
    {
        this.key           = Objects.requireNonNull(key,"key");
        this.type          = Objects.requireNonNull(type,"type");
        this.defaultValue  = Objects.requireNonNull(defaultValue,"defaultValue");
        this.allowedValues = allowedValues == null ? List.of() : List.copyOf(allowedValues);
        this.maxLength     = maxLength;
        this.minimum       = minimum == null ? null : minimum.doubleValue();
        this.maximum       = maximum == null ? null : maximum.doubleValue();

        if (this.minimum != null && this.maximum != null && this.minimum > this.maximum)
            throw new IllegalArgumentException("preference " + key + " has a minimum above its maximum");

        if (key.isBlank())
            throw new IllegalArgumentException("preference key must not be blank");

        if (type == PreferenceType.ENUM && this.allowedValues.isEmpty())
            throw new IllegalArgumentException("preference " + key + " is an ENUM without allowed values");

        if (maxLength < 1)
            throw new IllegalArgumentException("preference " + key + " has an invalid maximum length");

        if (!isValid(defaultValue))
            throw new IllegalArgumentException("preference " + key + " has an invalid default value");
    }

    public static PreferenceDefinition
    string(String key,String defaultValue)
    {
        return new PreferenceDefinition(key,PreferenceType.STRING,defaultValue,List.of());
    }

    public static PreferenceDefinition
    string(String key,String defaultValue,int maxLength)
    {
        return new PreferenceDefinition(key,PreferenceType.STRING,defaultValue,List.of(),maxLength);
    }

    public static PreferenceDefinition
    bool(String key,boolean defaultValue)
    {
        return new PreferenceDefinition(key,PreferenceType.BOOLEAN,defaultValue,List.of());
    }

    public static PreferenceDefinition
    number(String key,Number defaultValue)
    {
        return new PreferenceDefinition(key,PreferenceType.NUMBER,defaultValue,List.of());
    }

    public static PreferenceDefinition
    number(String key,Number defaultValue,Number minimum,Number maximum)
    {
        return new PreferenceDefinition(key,PreferenceType.NUMBER,defaultValue,List.of(),DEFAULT_MAX_LENGTH,minimum,maximum);
    }

    public static PreferenceDefinition
    enumeration(String key,List<String> allowedValues,String defaultValue)
    {
        return new PreferenceDefinition(key,PreferenceType.ENUM,defaultValue,List.copyOf(allowedValues));
    }

    public boolean
    isValid(Object value)
    {
        switch (type)
        {
            case STRING:
                return value instanceof String text && text.length() <= maxLength;
            case BOOLEAN:
                return value instanceof Boolean;
            case NUMBER:
                return value instanceof Number number && isInRange(number.doubleValue());
            case ENUM:
                return value instanceof String && allowedValues.contains(value);
            default:
                return false;
        }
    }

    public String
    getKey() { return key; }

    public PreferenceType
    getType() { return type; }

    public Object
    getDefaultValue() { return defaultValue; }

    public List<Object>
    getAllowedValues() { return allowedValues; }

    public int
    getMaxLength() { return maxLength; }

    public Double
    getMinimum() { return minimum; }

    public Double
    getMaximum() { return maximum; }

    private boolean
    isInRange(double value)
    {
        return !Double.isNaN(value) && (minimum == null || value >= minimum) && (maximum == null || value <= maximum);
    }
}

//////////////////////////////////////////////////////////////////////////////
