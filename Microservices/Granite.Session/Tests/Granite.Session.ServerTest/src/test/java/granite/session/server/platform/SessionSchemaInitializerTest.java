//////////////////////////////////////////////////////////////////////////////
// SessionSchemaInitializerTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.platform;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class SessionSchemaInitializerTest
{
    private static final ByteArrayResource SCRIPT =
        new ByteArrayResource("CREATE TABLE IF NOT EXISTS Marker (id INT);".getBytes(StandardCharsets.UTF_8));

    public static boolean
    inRecovery() { return true; }

    public static boolean
    notInRecovery() { return false; }

    @Test
    public void
    runsScriptWhenRecoveryStatusIsUnavailable()
        throws Exception
    {
        JdbcDataSource dataSource = dataSource();

        new SessionSchemaInitializer(dataSource,SCRIPT).afterPropertiesSet();

        assertTrue(markerExists(dataSource));
    }

    @Test
    public void
    runsScriptOnPrimary()
        throws Exception
    {
        JdbcDataSource dataSource = dataSource();

        recovery(dataSource,"notInRecovery");
        new SessionSchemaInitializer(dataSource,SCRIPT).afterPropertiesSet();

        assertTrue(markerExists(dataSource));
    }

    @Test
    public void
    skipsScriptOnStandby()
        throws Exception
    {
        JdbcDataSource           dataSource  = dataSource();
        SessionSchemaInitializer initializer = new SessionSchemaInitializer(dataSource,SCRIPT);

        recovery(dataSource,"inRecovery");
        initializer.afterPropertiesSet();

        assertTrue(initializer.isStandby());
        assertFalse(markerExists(dataSource));
    }

    private static JdbcDataSource
    dataSource()
    {
        JdbcDataSource dataSource = new JdbcDataSource();

        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        return dataSource;
    }

    private static void
    recovery(JdbcDataSource dataSource,String method)
        throws SQLException
    {
        try (Connection connection = dataSource.getConnection();
             Statement  statement  = connection.createStatement())
        {
            statement.execute(
                "CREATE ALIAS PG_IS_IN_RECOVERY FOR '" + SessionSchemaInitializerTest.class.getName() + "." + method + "'");
        }
    }

    private static boolean
    markerExists(JdbcDataSource dataSource)
        throws SQLException
    {
        try (Connection connection = dataSource.getConnection();
             ResultSet  tables     = connection.getMetaData().getTables(null,null,"MARKER",null))
        {
            return tables.next();
        }
    }
}

//////////////////////////////////////////////////////////////////////////////
