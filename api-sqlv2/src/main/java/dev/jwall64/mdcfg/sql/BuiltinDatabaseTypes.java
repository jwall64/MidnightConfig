package dev.jwall64.mdcfg.sql;

import java.util.Properties;

import dev.jwall64.mdcfg.serializer.ObjectSerializer;
import dev.jwall64.mdcfg.serializer.Serializer;

public class BuiltinDatabaseTypes {

    public record MySqlConfig(String host, int port, String username, String password, String database) {
        public static Serializer<MySqlConfig> SERIALIZER = ObjectSerializer.create(
                Serializer.STRING.entry("host", MySqlConfig::host),
                Serializer.INT.entry("port", MySqlConfig::port).orElse(3306),
                Serializer.STRING.entry("username", MySqlConfig::username),
                Serializer.STRING.entry("password", MySqlConfig::password),
                Serializer.STRING.entry("database", MySqlConfig::database),
                MySqlConfig::new
        );
    }

    public static DatabaseType<MySqlConfig> MYSQL = new DatabaseType<MySqlConfig>() {

        @Override
        public SqlConnectionInfo getConnectionInfo(MySqlConfig config) {
            return new SqlConnectionInfo(
                "jdbc:mysql://" + config.host() + ":" + config.port() + "/" + config.database(),
                config.username(),
                config.password(),
                new Properties()
            );
        }

        @Override
        public Serializer<MySqlConfig> configSerializer() { return MySqlConfig.SERIALIZER; }

    };

}
