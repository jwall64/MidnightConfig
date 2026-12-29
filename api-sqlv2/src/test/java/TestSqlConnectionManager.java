import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.zaxxer.hikari.HikariDataSource;

import dev.jwall64.mdcfg.ConfigSection;
import dev.jwall64.mdcfg.sqlv2.BuiltinDatabaseTypes;
import dev.jwall64.mdcfg.sqlv2.SqlConnectionManager;

public class TestSqlConnectionManager {

    @Test
    public void testCreateH2() throws SQLException {
        ConfigSection config = new ConfigSection()
                .with("type", "h2")
                .with("url", "mem:manager_h2")
                .with("max_pool_size", 2)
                .with("connection_timeout", 15000);

        SqlConnectionManager manager = SqlConnectionManager.create(config).orElseThrow();
        Assertions.assertSame(BuiltinDatabaseTypes.H2, manager.type());
        Assertions.assertTrue(manager.dataSource() instanceof HikariDataSource);

        HikariDataSource ds = (HikariDataSource) manager.dataSource();
        try {
            Assertions.assertEquals(2, ds.getMaximumPoolSize());
            Assertions.assertEquals(15000, ds.getConnectionTimeout());
            assertQuery(manager.connect());
            assertQuery(manager.connectAsync().join());
        } finally {
            TestUtil.closeDataSource(manager);
        }
    }

    @Test
    public void testCreateH2RelativePath() throws IOException, SQLException {
        Path dir = TestUtil.relativeTempDir();
        try {
            String relative = dir.getFileName().toString() + "/manager_h2";
            SqlConnectionManager manager = SqlConnectionManager.create(new ConfigSection()
                    .with("type", "h2")
                    .with("file", relative)).orElseThrow();
            try {
                Assertions.assertSame(BuiltinDatabaseTypes.H2, manager.type());
                assertQuery(manager.connect());
                Assertions.assertTrue(Files.exists(dir.resolve("manager_h2.mv.db")));
            } finally {
                TestUtil.closeDataSource(manager);
            }
        } finally {
            TestUtil.deleteRecursively(dir);
        }
    }

    @Test
    public void testCreateSqlite() throws IOException, SQLException {
        SqlConnectionManager memory = SqlConnectionManager.create(new ConfigSection()
                .with("type", "sqlite")
                .with("url", ":memory:")).orElseThrow();
        try {
            Assertions.assertSame(BuiltinDatabaseTypes.SQLITE, memory.type());
            assertQuery(memory.connect());
        } finally {
            TestUtil.closeDataSource(memory);
        }

        Path dir = TestUtil.relativeTempDir();
        try {
            String relative = dir.getFileName().toString() + "/manager_sqlite.db";
            SqlConnectionManager file = SqlConnectionManager.create(new ConfigSection()
                    .with("type", "sqlite")
                    .with("file", relative)).orElseThrow();
            try {
                assertQuery(file.connect());
                Assertions.assertTrue(Files.exists(dir.resolve("manager_sqlite.db")));
            } finally {
                TestUtil.closeDataSource(file);
            }
        } finally {
            TestUtil.deleteRecursively(dir);
        }
    }

    @Test
    public void testCreateInvalidConfig() {
        Assertions.assertTrue(SqlConnectionManager.create(new ConfigSection()
                .with("type", "unknown")
                .with("url", "mem:test")).isEmpty());
        Assertions.assertTrue(SqlConnectionManager.create(new ConfigSection()
                .with("url", "mem:test")).isEmpty());
        Assertions.assertTrue(SqlConnectionManager.create(new ConfigSection()
                .with("type", "h2")).isEmpty());
        Assertions.assertTrue(SqlConnectionManager.create(new ConfigSection()).isEmpty());
    }

    private static void assertQuery(Connection connection) throws SQLException {
        try(connection) {
            TestUtil.assertQuery(connection);
        }
    }

}
