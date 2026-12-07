//////////////////////////////////////////////////////////////////////////////
// MetricSample.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public
class MetricSample
{
    private final String             name;
    private final Map<String,String> labels;
    private final double             value;

    public
    MetricSample(String n,Map<String,String> l,double v)
    {
        name   = n;
        labels = l == null ? new TreeMap<>() : new TreeMap<>(l);
        value  = v;
    }

    public static List<MetricSample>
    parse(String text)
    {
        List<MetricSample> samples = new ArrayList<>();

        if (text == null)
            return samples;

        for (String raw : text.split("\n"))
        {
            String line = raw.trim();

            if (line.isEmpty() || line.startsWith("#"))
                continue;

            try
            {
                samples.add(parseLine(line));
            }
            catch (RuntimeException e)
            {
                continue;
            }
        }

        return samples;
    }

    public String
    getName() { return name; }

    public Map<String,String>
    getLabels() { return labels; }

    public String
    getLabel(String key) { return labels.getOrDefault(key,""); }

    public double
    getValue() { return value; }

    private static MetricSample
    parseLine(String line)
    {
        int                brace  = line.indexOf('{');
        int                close  = brace < 0 ? -1 : line.lastIndexOf('}');
        int                space  = close < 0 ? line.indexOf(' ') : line.indexOf(' ',close);
        String             name   = brace < 0 ? line.substring(0,space) : line.substring(0,brace);
        Map<String,String> labels = brace < 0 ? Map.of() : parseLabels(line.substring(brace + 1,close));
        String[]           rest   = line.substring(space + 1).trim().split("\\s+");

        return new MetricSample(name,labels,Double.parseDouble(rest[0]));
    }

    private static Map<String,String>
    parseLabels(String text)
    {
        Map<String,String> labels = new TreeMap<>();
        int                index  = 0;

        while (index < text.length())
        {
            int equals = text.indexOf('=',index);

            if (equals < 0)
                break;

            String        key   = text.substring(index,equals).trim().replaceFirst("^,","").trim();
            StringBuilder value = new StringBuilder();
            int           at    = equals + 2;

            while (at < text.length() && text.charAt(at) != '"')
            {
                if (text.charAt(at) == '\\' && at + 1 < text.length())
                    at++;

                value.append(text.charAt(at));
                at++;
            }

            labels.put(key,value.toString());
            index = at + 1;

            if (index < text.length() && text.charAt(index) == ',')
                index++;
        }

        return labels;
    }
}

//////////////////////////////////////////////////////////////////////////////
