import java.sql.Connection;
import java.sql.SQLException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.zaxxer.hikari.HikariDataSource;

import dev.jwall64.mdcfg.ConfigSection;
import dev.jwall64.mdcfg.serializer.ConfigContext;
import dev.jwall64.mdcfg.sqlv2.BuiltinDatabaseTypes;
import dev.jwall64.mdcfg.sqlv2.PresetRegistry;
import dev.jwall64.mdcfg.sqlv2.SqlConnectionManager;

public class TestPresetRegistry {

    @Test
    public void testSerializerAndCreate() throws SQLException {
        ConfigSection presets = new ConfigSection()
                .with("default", new ConfigSection()
                        .with("type", "h2")
                        .with("url", "mem:preset_default"))
                .with("sqlite", new ConfigSection()
                        .with("type", "sqlite")
                        .with("url", ":memory:"));

        PresetRegistry registry = PresetRegistry.SERIALIZER
                .deserialize(ConfigContext.INSTANCE, presets).getOrThrow();
        Assertions.assertEquals(presets, PresetRegistry.SERIALIZER
                .serialize(ConfigContext.INSTANCE, registry).getOrThrow().asSection());

        Assertions.assertTrue(registry.create("missing").isEmpty());

        SqlConnectionManager h2 = registry.create("default").orElseThrow();
        try {
            Assertions.assertSame(BuiltinDatabaseTypes.H2, h2.type());
            assertQuery(h2.connect());
        } finally {
            TestUtil.closeDataSource(h2);
        }

        SqlConnectionManager sqlite = registry.create("sqlite").orElseThrow();
        try {
            Assertions.assertSame(BuiltinDatabaseTypes.SQLITE, sqlite.type());
            assertQuery(sqlite.connect());
        } finally {
            TestUtil.closeDataSource(sqlite);
        }
    }

    @Test
    public void testCreateWithOverrides() throws SQLException {
        ConfigSection base = new ConfigSection()
                .with("type", "h2")
                .with("url", "jdbc:h2:mem:preset_base");
        PresetRegistry registry = PresetRegistry.SERIALIZER
                .deserialize(ConfigContext.INSTANCE, new ConfigSection().with("default", base))
                .getOrThrow();

        SqlConnectionManager overridden = registry.create("default", new ConfigSection()
                .with("url", "jdbc:h2:mem:preset_override")
                .with("max_pool_size", 3)).orElseThrow();
        try {
            Assertions.assertEquals(3, ((HikariDataSource) overridden.dataSource()).getMaximumPoolSize());
            assertQuery(overridden.connect());
        } finally {
            TestUtil.closeDataSource(overridden);
        }

        // Overrides must not modify the stored preset
        SqlConnectionManager original = registry.create("default").orElseThrow();
        try {
            assertQuery(original.connect());
        } finally {
            TestUtil.closeDataSource(original);
        }

        Assertions.assertTrue(registry.create("missing", new ConfigSection()).isEmpty());
    }

    private static void assertQuery(Connection connection) throws SQLException {
        try(connection) {
            TestUtil.assertQuery(connection);
        }
    }

}
