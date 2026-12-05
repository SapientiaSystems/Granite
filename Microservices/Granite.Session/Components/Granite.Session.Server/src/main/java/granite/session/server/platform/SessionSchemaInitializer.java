//////////////////////////////////////////////////////////////////////////////
// SessionSchemaInitializer.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.platform;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public
class SessionSchemaInitializer
    implements InitializingBean
{
    private static final Logger logger = LogManager.getLogger(SessionSchemaInitializer.class);

    private final DataSource dataSource;
    private final Resource   script;

    public
    SessionSchemaInitializer(DataSource dataSource,Resource script)
    {
        this.dataSource = dataSource;
        this.script     = script;
    }

    @Override
    public void
    afterPropertiesSet()
        throws SQLException
    {
        if (isStandby())
        {
            logger.info("database is a read-only standby; {} skipped",script.getFilename());
            return;
        }

        new ResourceDatabasePopulator(script).execute(dataSource);
    }

    public boolean
    isStandby()
        throws SQLException
    {
        try (Connection connection = dataSource.getConnection();
             Statement  statement  = connection.createStatement())
        {
            try (ResultSet result = statement.executeQuery("select pg_is_in_recovery()"))
            {
                return result.next() && result.getBoolean(1);
            }
            catch (SQLException unsupported)
            {
                return false;
            }
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
