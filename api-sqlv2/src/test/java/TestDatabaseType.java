import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import dev.jwall64.mdcfg.ConfigPrimitive;
import dev.jwall64.mdcfg.ConfigSection;
import dev.jwall64.mdcfg.serializer.ConfigContext;
import dev.jwall64.mdcfg.serializer.Serializer;
import dev.jwall64.mdcfg.sqlv2.BuiltinDatabaseTypes;
import dev.jwall64.mdcfg.sqlv2.DatabaseType;
import dev.jwall64.mdcfg.sqlv2.SqlConnectionInfo;

public class TestDatabaseType {

    @BeforeAll
    public static void registerBuiltins() {
        Assertions.assertNotNull(BuiltinDatabaseTypes.H2.id());
    }

    @Test
    public void testPrefabSerializerRoundTrip() {
        ConfigSection h2 = new ConfigSection()
                .with("type", "h2")
                .with("url", "mem:prefab")
                .with("username", "sa")
                .with("password", "");
        assertPrefabRoundTrip(h2);

        ConfigSection sqlite = new ConfigSection()
                .with("type", "sqlite")
                .with("url", "prefab_sqlite.db");
        assertPrefabRoundTrip(sqlite);
        // Alternate keys are accepted on deserialization and normalized to "url" on serialization
        Assertions.assertEquals(DatabaseType.PREFAB_SERIALIZER
                        .deserialize(ConfigContext.INSTANCE, sqlite).getOrThrow(),
                DatabaseType.PREFAB_SERIALIZER
                        .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                                .with("type", "sqlite")
                                .with("file", "prefab_sqlite.db"))
                        .getOrThrow());

        ConfigSection postgres = new ConfigSection()
                .with("type", "postgres")
                .with("host", "localhost")
                .with("username", "user")
                .with("password", "pass")
                .with("database", "db");
        assertPrefabRoundTrip(new ConfigSection()
                .with("type", "postgres")
                .with("host", "localhost")
                .with("port", 5432)
                .with("username", "user")
                .with("password", "pass")
                .with("database", "db"));
        // Default port is filled in by the config serializer
        DatabaseType.Prefab<?> pgPrefab = DatabaseType.PREFAB_SERIALIZER
                .deserialize(ConfigContext.INSTANCE, postgres).getOrThrow();
        Assertions.assertSame(BuiltinDatabaseTypes.POSTGRES, pgPrefab.type());
        Assertions.assertEquals("jdbc:postgresql://localhost:5432/db",
                pgPrefab.getConnectionInfo().jdbcUrl());
    }

    @Test
    public void testPrefabSerializerFailures() {
        // Missing or unknown type
        Assertions.assertTrue(DatabaseType.PREFAB_SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigSection().with("url", "mem:test"))
                .get().isEmpty());
        Assertions.assertTrue(DatabaseType.PREFAB_SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigSection()
                        .with("type", "unknown")
                        .with("url", "mem:test"))
                .get().isEmpty());
        Assertions.assertTrue(DatabaseType.PREFAB_SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigPrimitive("h2"))
                .get().isEmpty());
        Assertions.assertTrue(DatabaseType.PREFAB_SERIALIZER
                .deserialize(ConfigContext.INSTANCE, ConfigPrimitive.NULL)
                .get().isEmpty());

        // Missing required config key for the selected type
        Assertions.assertTrue(DatabaseType.PREFAB_SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigSection().with("type", "h2"))
                .get().isEmpty());

        // Unregistered type cannot be serialized
        DatabaseType<Object> unregistered = new DatabaseType<>() {
            @Override
            public SqlConnectionInfo getConnectionInfo(Object config) { return null; }
            @Override
            public Serializer<Object> configSerializer() { return null; }
        };
        Assertions.assertTrue(DatabaseType.PREFAB_SERIALIZER
                .serialize(ConfigContext.INSTANCE, new DatabaseType.Prefab<>(unregistered, new Object()))
                .get().isEmpty());
    }

    private static void assertPrefabRoundTrip(ConfigSection expected) {
        DatabaseType.Prefab<?> prefab = DatabaseType.PREFAB_SERIALIZER
                .deserialize(ConfigContext.INSTANCE, expected).getOrThrow();
        Assertions.assertEquals(expected.get("type"), DatabaseType.SERIALIZER
                .serialize(ConfigContext.INSTANCE, prefab.type()).getOrThrow());
        Assertions.assertEquals(expected, DatabaseType.PREFAB_SERIALIZER
                .serialize(ConfigContext.INSTANCE, prefab).getOrThrow().asSection());
    }

}
