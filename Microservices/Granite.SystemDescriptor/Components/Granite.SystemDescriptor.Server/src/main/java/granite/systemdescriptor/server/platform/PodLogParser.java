//////////////////////////////////////////////////////////////////////////////
// PodLogParser.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.service.requestreply.PodLogLineData;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public
class PodLogParser
{
    public
    PodLogParser() {}

    public List<PodLogLineData>
    parse(String log,String sinceTime)
    {
        List<PodLogLineData> lines = new ArrayList<>();
        Instant              since = toInstant(sinceTime);

        if (log == null || log.isEmpty())
            return lines;

        for (String raw : log.split("\\r?\\n"))
        {
            if (raw.isEmpty())
                continue;

            int     space     = raw.indexOf(' ');
            String  timestamp = space > 0 ? raw.substring(0,space) : null;
            Instant instant   = toInstant(timestamp);

            if (instant == null)
            {
                lines.add(new PodLogLineData().setText(raw));
                continue;
            }

            if (since != null && !instant.isAfter(since))
                continue;

            lines.add(new PodLogLineData().setTimestamp(timestamp).setText(raw.substring(space + 1)));
        }

        return lines;
    }

    public String
    lastTimestamp(List<PodLogLineData> lines,String sinceTime)
    {
        for (int i = lines.size() - 1; i >= 0; i--)
            if (lines.get(i).getTimestamp() != null)
                return lines.get(i).getTimestamp();

        return sinceTime;
    }

    private static Instant
    toInstant(String value)
    {
        if (value == null || value.isEmpty())
            return null;

        try
        {
            return Instant.parse(value);
        }
        catch (DateTimeParseException e)
        {
            return null;
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
