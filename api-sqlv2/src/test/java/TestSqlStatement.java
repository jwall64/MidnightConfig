import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import dev.jwall64.mdcfg.serializer.Serializer;
import dev.jwall64.mdcfg.sqlv2.BuiltinDatabaseTypes;
import dev.jwall64.mdcfg.sqlv2.DatabaseType;
import dev.jwall64.mdcfg.sqlv2.SqlConnectionInfo;
import dev.jwall64.mdcfg.sqlv2.SqlStatement;

public class TestSqlStatement {

    @Test
    public void testPrepareForBuiltinTypes() throws SQLException {
        SqlStatement statement = SqlStatement.byDatabaseType(Map.of(
                "h2", "SELECT 1",
                "sqlite", "SELECT 1"));

        try(Connection conn = DriverManager.getConnection("jdbc:h2:mem:stmt_h2");
            PreparedStatement prepared = statement.prepare(BuiltinDatabaseTypes.H2, conn);
            ResultSet rs = prepared.executeQuery()) {
            Assertions.assertTrue(rs.next());
            Assertions.assertEquals(1, rs.getInt(1));
        }

        try(Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:");
            PreparedStatement prepared = statement.prepare(BuiltinDatabaseTypes.SQLITE, conn);
            ResultSet rs = prepared.executeQuery()) {
            Assertions.assertTrue(rs.next());
            Assertions.assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    public void testUnsupportedAndUnregisteredTypes() throws SQLException {
        SqlStatement statement = SqlStatement.byDatabaseType(Map.of("h2", "SELECT 1"));

        try(Connection conn = DriverManager.getConnection("jdbc:h2:mem:stmt_unsupported")) {
            Assertions.assertThrows(SQLException.class,
                    () -> statement.prepare(BuiltinDatabaseTypes.SQLITE, conn));

            DatabaseType<Object> unregistered = new DatabaseType<>() {
                @Override
                public SqlConnectionInfo getConnectionInfo(Object config) { return null; }
                @Override
                public Serializer<Object> configSerializer() { return null; }
            };
            Assertions.assertNull(unregistered.id());
            Assertions.assertThrows(SQLException.class,
                    () -> statement.prepare(unregistered, conn));
        }
    }

}
