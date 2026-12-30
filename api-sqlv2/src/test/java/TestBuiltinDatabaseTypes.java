import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import dev.jwall64.mdcfg.ConfigPrimitive;
import dev.jwall64.mdcfg.ConfigSection;
import dev.jwall64.mdcfg.serializer.ConfigContext;
import dev.jwall64.mdcfg.sqlv2.BuiltinDatabaseTypes;
import dev.jwall64.mdcfg.sqlv2.DatabaseType;
import dev.jwall64.mdcfg.sqlv2.SqlConnectionInfo;

public class TestBuiltinDatabaseTypes {

    @Test
    public void testH2() throws IOException {
        BuiltinDatabaseTypes.H2Config config = BuiltinDatabaseTypes.H2.configSerializer()
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("url", "mem:test")
                        .with("username", "sa")
                        .with("password", ""))
                .getOrThrow();

        SqlConnectionInfo info = BuiltinDatabaseTypes.H2.getConnectionInfo(config);
        Assertions.assertEquals("jdbc:h2:mem:test", info.jdbcUrl());
        Assertions.assertEquals("sa", info.username());
        Assertions.assertEquals("", info.password());
        Assertions.assertNotNull(info.additionalProperties());
        assertConnectable(info);

        // Alternate keys and optional credentials
        BuiltinDatabaseTypes.H2Config fileConfig = BuiltinDatabaseTypes.H2.configSerializer()
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("path", "./test_h2"))
                .getOrThrow();
        SqlConnectionInfo fileInfo = BuiltinDatabaseTypes.H2.getConnectionInfo(fileConfig);
        Assertions.assertEquals("jdbc:h2:./test_h2", fileInfo.jdbcUrl());
        Assertions.assertNull(fileInfo.username());
        Assertions.assertNull(fileInfo.password());

        // Full JDBC URLs are kept as-is
        Assertions.assertEquals("jdbc:h2:mem:test", BuiltinDatabaseTypes.H2.getConnectionInfo(
                new BuiltinDatabaseTypes.H2Config("jdbc:h2:mem:test")).jdbcUrl());

        Assertions.assertEquals(new ConfigSection()
                        .with("url", "mem:test")
                        .with("username", "sa")
                        .with("password", ""),
                BuiltinDatabaseTypes.H2.configSerializer()
                        .serialize(ConfigContext.INSTANCE, config)
                        .getOrThrow()
                        .asSection());

        // In-memory URLs with options
        SqlConnectionInfo memOptions = BuiltinDatabaseTypes.H2.getConnectionInfo(
                new BuiltinDatabaseTypes.H2Config("mem:test_options;DB_CLOSE_DELAY=-1"));
        Assertions.assertEquals("jdbc:h2:mem:test_options;DB_CLOSE_DELAY=-1", memOptions.jdbcUrl());
        assertConnectable(memOptions);

        // Special H2 URL schemes are preserved
        Assertions.assertEquals("jdbc:h2:~/home_db", h2Url("~/home_db"));
        Assertions.assertEquals("jdbc:h2:tcp://localhost/test", h2Url("tcp://localhost/test"));
        Assertions.assertEquals("jdbc:h2:ssl://localhost/test", h2Url("ssl://localhost/test"));

        // Relative file paths: H2 rejects implicitly relative paths such as "jdbc:h2:name",
        // so they must be made explicitly relative ("./name") or absolute.
        Path dir = TestUtil.relativeTempDir();
        try {
            String dirName = dir.getFileName().toString();

            String bare = h2Url(dirName + "/bare_h2");
            Assertions.assertEquals("jdbc:h2:./" + dirName + "/bare_h2", bare);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", bare, null, null, null));

            String bareFilePrefix = h2Url("file:" + dirName + "/bare_file_h2");
            Assertions.assertEquals("jdbc:h2:file:./" + dirName + "/bare_file_h2", bareFilePrefix);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", bareFilePrefix, null, null, null));

            String explicit = h2Url("./" + dirName + "/explicit_h2;MODE=MySQL");
            Assertions.assertEquals("jdbc:h2:./" + dirName + "/explicit_h2;MODE=MySQL", explicit);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", explicit, null, null, null));

            String absolute = h2Url(dir.toAbsolutePath().resolve("absolute_h2").toString());
            Assertions.assertEquals("jdbc:h2:" + dir.toAbsolutePath().resolve("absolute_h2"), absolute);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", absolute, null, null, null));
        } finally {
            TestUtil.deleteRecursively(dir);
        }
    }

    @Test
    public void testSqlite() throws IOException {
        BuiltinDatabaseTypes.SqliteConfig config = BuiltinDatabaseTypes.SQLITE.configSerializer()
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("url", ":memory:"))
                .getOrThrow();

        SqlConnectionInfo info = BuiltinDatabaseTypes.SQLITE.getConnectionInfo(config);
        Assertions.assertEquals("jdbc:sqlite::memory:", info.jdbcUrl());
        Assertions.assertNull(info.username());
        Assertions.assertNull(info.password());
        Assertions.assertNotNull(info.additionalProperties());
        assertConnectable(info);

        BuiltinDatabaseTypes.SqliteConfig fileConfig = BuiltinDatabaseTypes.SQLITE.configSerializer()
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("file", "test_sqlite.db"))
                .getOrThrow();
        Assertions.assertEquals("jdbc:sqlite:test_sqlite.db",
                BuiltinDatabaseTypes.SQLITE.getConnectionInfo(fileConfig).jdbcUrl());
        assertConnectable(BuiltinDatabaseTypes.SQLITE.getConnectionInfo(fileConfig));

        Assertions.assertEquals("jdbc:sqlite::memory:", BuiltinDatabaseTypes.SQLITE.getConnectionInfo(
                new BuiltinDatabaseTypes.SqliteConfig("jdbc:sqlite::memory:")).jdbcUrl());

        Assertions.assertEquals(new ConfigSection().with("url", ":memory:"),
                BuiltinDatabaseTypes.SQLITE.configSerializer()
                        .serialize(ConfigContext.INSTANCE, config)
                        .getOrThrow()
                        .asSection());

        // Alternate key "path" and shared in-memory URLs
        Assertions.assertEquals("jdbc:sqlite::memory:?cache=shared", sqliteUrl("path", ":memory:?cache=shared"));

        // SQLite accepts relative file paths directly
        Path dir = TestUtil.relativeTempDir();
        try {
            String dirName = dir.getFileName().toString();

            String bare = sqliteUrl("file", dirName + "/bare_sqlite.db");
            Assertions.assertEquals("jdbc:sqlite:" + dirName + "/bare_sqlite.db", bare);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", bare, null, null, null));
            Assertions.assertTrue(Files.exists(Paths.get(dirName, "bare_sqlite.db")));

            String explicit = sqliteUrl("url", "./" + dirName + "/explicit_sqlite.db");
            Assertions.assertEquals("jdbc:sqlite:./" + dirName + "/explicit_sqlite.db", explicit);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", explicit, null, null, null));

            String filePrefix = sqliteUrl("url", "file:" + dirName + "/file_prefix_sqlite.db");
            Assertions.assertEquals("jdbc:sqlite:file:" + dirName + "/file_prefix_sqlite.db", filePrefix);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", filePrefix, null, null, null));

            String absolute = sqliteUrl("path", dir.toAbsolutePath().resolve("absolute_sqlite.db").toString());
            Assertions.assertEquals("jdbc:sqlite:" + dir.toAbsolutePath().resolve("absolute_sqlite.db"), absolute);
            assertConnectable(new SqlConnectionInfo("org.h2.Driver", absolute, null, null, null));
        } finally {
            TestUtil.deleteRecursively(dir);
            Files.deleteIfExists(Paths.get("test_sqlite.db"));
        }
    }

    @Test
    public void testMySql() {
        BuiltinDatabaseTypes.MySqlConfig config = BuiltinDatabaseTypes.MySqlConfig.SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("host", "localhost")
                        .with("username", "user")
                        .with("password", "pass")
                        .with("database", "db"))
                .getOrThrow();

        SqlConnectionInfo info = BuiltinDatabaseTypes.MYSQL.getConnectionInfo(config);
        Assertions.assertEquals("jdbc:mysql://localhost:3306/db", info.jdbcUrl());
        Assertions.assertEquals("user", info.username());
        Assertions.assertEquals("pass", info.password());
        Assertions.assertNotNull(info.additionalProperties());

        Assertions.assertEquals(new ConfigSection()
                        .with("host", "localhost")
                        .with("port", 3306)
                        .with("username", "user")
                        .with("password", "pass")
                        .with("database", "db"),
                BuiltinDatabaseTypes.MYSQL.configSerializer()
                        .serialize(ConfigContext.INSTANCE, config)
                        .getOrThrow()
                        .asSection());

        SqlConnectionInfo custom = BuiltinDatabaseTypes.MYSQL.getConnectionInfo(
                new BuiltinDatabaseTypes.MySqlConfig("db.example.com", 3307, "admin", "secret", "prod"));
        Assertions.assertEquals("jdbc:mysql://db.example.com:3307/prod", custom.jdbcUrl());
    }

    @Test
    public void testPostgres() {
        BuiltinDatabaseTypes.PostgresConfig config = BuiltinDatabaseTypes.POSTGRES.configSerializer()
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("host", "localhost")
                        .with("username", "user")
                        .with("password", "pass")
                        .with("database", "db"))
                .getOrThrow();

        SqlConnectionInfo info = BuiltinDatabaseTypes.POSTGRES.getConnectionInfo(config);
        Assertions.assertEquals("jdbc:postgresql://localhost:5432/db", info.jdbcUrl());
        Assertions.assertEquals("user", info.username());
        Assertions.assertEquals("pass", info.password());
        Assertions.assertNotNull(info.additionalProperties());

        BuiltinDatabaseTypes.PostgresConfig custom = BuiltinDatabaseTypes.POSTGRES.configSerializer()
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("host", "db.example.com")
                        .with("port", 5433)
                        .with("username", "admin")
                        .with("password", "secret")
                        .with("database", "prod"))
                .getOrThrow();
        Assertions.assertEquals("jdbc:postgresql://db.example.com:5433/prod",
                BuiltinDatabaseTypes.POSTGRES.getConnectionInfo(custom).jdbcUrl());

        Assertions.assertEquals(new ConfigSection()
                        .with("host", "localhost")
                        .with("port", 5432)
                        .with("username", "user")
                        .with("password", "pass")
                        .with("database", "db"),
                BuiltinDatabaseTypes.POSTGRES.configSerializer()
                        .serialize(ConfigContext.INSTANCE, config)
                        .getOrThrow()
                        .asSection());

        Assertions.assertEquals(new ConfigSection()
                        .with("host", "db.example.com")
                        .with("port", 5433)
                        .with("username", "admin")
                        .with("password", "secret")
                        .with("database", "prod"),
                BuiltinDatabaseTypes.POSTGRES.configSerializer()
                        .serialize(ConfigContext.INSTANCE, custom)
                        .getOrThrow()
                        .asSection());
    }

    @Test
    public void testDatabaseTypeRegistry() {
        Assertions.assertSame(BuiltinDatabaseTypes.MYSQL, DatabaseType.TYPES.get("mysql"));
        Assertions.assertSame(BuiltinDatabaseTypes.H2, DatabaseType.TYPES.get("h2"));
        Assertions.assertSame(BuiltinDatabaseTypes.SQLITE, DatabaseType.TYPES.get("sqlite"));
        Assertions.assertSame(BuiltinDatabaseTypes.POSTGRES, DatabaseType.TYPES.get("postgres"));

        Assertions.assertEquals("mysql", BuiltinDatabaseTypes.MYSQL.id());
        Assertions.assertEquals("h2", BuiltinDatabaseTypes.H2.id());
        Assertions.assertEquals("sqlite", BuiltinDatabaseTypes.SQLITE.id());
        Assertions.assertEquals("postgres", BuiltinDatabaseTypes.POSTGRES.id());

        Assertions.assertSame(BuiltinDatabaseTypes.H2, DatabaseType.SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigPrimitive("h2"))
                .getOrThrow());
        Assertions.assertTrue(DatabaseType.SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigPrimitive("unknown"))
                .get().isEmpty());
        Assertions.assertEquals(new ConfigPrimitive("sqlite"), DatabaseType.SERIALIZER
                .serialize(ConfigContext.INSTANCE, BuiltinDatabaseTypes.SQLITE)
                .getOrThrow());

        DatabaseType.Prefab<?> prefab = BuiltinDatabaseTypes.H2.prefabSerializer()
                .deserialize(ConfigContext.INSTANCE, new ConfigSection().with("url", "mem:prefab"))
                .getOrThrow();
        Assertions.assertSame(BuiltinDatabaseTypes.H2, prefab.type());
        Assertions.assertEquals("jdbc:h2:mem:prefab", prefab.getConnectionInfo().jdbcUrl());
        assertConnectable(prefab.getConnectionInfo());
    }

    private static void assertConnectable(SqlConnectionInfo info) {
        TestUtil.assertConnectable(info);
    }

    private static String h2Url(String url) {
        return BuiltinDatabaseTypes.H2.getConnectionInfo(new BuiltinDatabaseTypes.H2Config(url)).jdbcUrl();
    }

    private static String sqliteUrl(String key, String url) {
        return BuiltinDatabaseTypes.SQLITE.getConnectionInfo(
                BuiltinDatabaseTypes.SQLITE.configSerializer()
                        .deserialize(ConfigContext.INSTANCE, new ConfigSection().with(key, url))
                        .getOrThrow()).jdbcUrl();
    }

}
