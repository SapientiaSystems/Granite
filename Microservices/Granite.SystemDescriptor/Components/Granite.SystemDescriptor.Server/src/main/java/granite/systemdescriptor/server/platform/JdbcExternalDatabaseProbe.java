//////////////////////////////////////////////////////////////////////////////
// JdbcExternalDatabaseProbe.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import granite.systemdescriptor.server.domain.DatabaseDescriptor;
import granite.systemdescriptor.service.requestreply.ConnectionCountData;
import granite.systemdescriptor.service.requestreply.DatabaseInstanceStatusData;
import granite.systemdescriptor.service.requestreply.DatabaseStatusData;
import granite.systemdescriptor.service.requestreply.ElementState;
import granite.systemdescriptor.service.requestreply.InstanceRole;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public
class JdbcExternalDatabaseProbe
    implements IExternalDatabaseProbe
{
    private static final String COUNTS =
        "select coalesce(usename,''),coalesce(application_name,''),coalesce(state,''),count(*) " +
        "from pg_stat_activity where datname = current_database() group by 1,2,3 order by 4 desc";
    private static final String SETTINGS =
        "select current_setting('max_connections')::int,pg_is_in_recovery()";

    private final SystemDescriptorSettings settings;
    private final Logger                   logger;

    public
    JdbcExternalDatabaseProbe(SystemDescriptorSettings s)
    {
        settings = s;
        logger   = LogManager.getLogger(JdbcExternalDatabaseProbe.class);
    }

    @Override
    public DatabaseStatusData
    probe(DatabaseDescriptor database)
    {
        DatabaseStatusData status =
            new DatabaseStatusData()
                .setName(database.getName())
                .setType(database.getType())
                .setMaxConnections(database.getMaxConnections());
        Properties         properties = new Properties();
        int                seconds    = (int)Math.max(1,settings.getTimeout().toSeconds());

        if (settings.getDatabaseUsername() != null)
            properties.setProperty("user",settings.getDatabaseUsername());

        if (settings.getDatabasePassword() != null)
            properties.setProperty("password",settings.getDatabasePassword());

        properties.setProperty("connectTimeout",Integer.toString(seconds));
        properties.setProperty("socketTimeout",Integer.toString(seconds * 3));
        properties.setProperty("prepareThreshold","0");
        properties.setProperty("ApplicationName","granite-systemdescriptor-probe");

        String url = "jdbc:postgresql://" + database.getEndpoint() + "/" + (database.getDatabase() == null ? "postgres" : database.getDatabase());

        try (Connection connection = DriverManager.getConnection(url,properties);
             Statement  statement  = connection.createStatement())
        {
            boolean replica = false;

            try (ResultSet result = statement.executeQuery(SETTINGS))
            {
                if (result.next())
                {
                    status.setMaxConnections(result.getInt(1));
                    replica = result.getBoolean(2);
                }
            }

            List<ConnectionCountData> counts = new ArrayList<>();
            int                       total  = 0;

            try (ResultSet result = statement.executeQuery(COUNTS))
            {
                while (result.next())
                {
                    counts.add(
                        new ConnectionCountData()
                            .setUser(result.getString(1))
                            .setApplication(result.getString(2))
                            .setState(result.getString(3))
                            .setCount(result.getInt(4)));
                    total += result.getInt(4);
                }
            }

            return
                status
                    .setState(ElementState.UP)
                    .setConnections(total)
                    .setConnectionCounts(counts)
                    .setInstances(
                        List.of(
                            new DatabaseInstanceStatusData()
                                .setPod(database.getEndpoint())
                                .setRole(replica ? InstanceRole.REPLICA : InstanceRole.PRIMARY)
                                .setReady(true)));
        }
        catch (Exception e)
        {
            logger.warn("Database {} unreachable: {}",database.getName(),e.getMessage());
            return status.setState(ElementState.DOWN);
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
