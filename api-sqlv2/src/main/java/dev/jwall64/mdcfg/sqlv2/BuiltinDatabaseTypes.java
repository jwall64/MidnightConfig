package dev.jwall64.mdcfg.sqlv2;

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

    public static DatabaseType<MySqlConfig> MYSQL = DatabaseType.register("mysql", new DatabaseType<MySqlConfig>() {

        @Override
        public SqlConnectionInfo getConnectionInfo(MySqlConfig config) {
            return new SqlConnectionInfo(
                "com.mysql.cj.jdbc.Driver",
                "jdbc:mysql://" + config.host() + ":" + config.port() + "/" + config.database(),
                config.username(),
                config.password(),
                new Properties()
            );
        }

        @Override
        public Serializer<MySqlConfig> configSerializer() { return MySqlConfig.SERIALIZER; }
    });

    public record H2Config(String url, String username, String password) {
        public static Serializer<H2Config> SERIALIZER = ObjectSerializer.create(
                Serializer.STRING.entry("url", H2Config::url).acceptKey("path").acceptKey("file"),
                Serializer.STRING.entry("username", H2Config::username).optional(),
                Serializer.STRING.entry("password", H2Config::password).optional(),
                H2Config::new
        );

        public H2Config(String url) {
            this(url, null, null);
        }
    }

    public static DatabaseType<H2Config> H2 = DatabaseType.register("h2", new DatabaseType<H2Config>() {

        @Override
        public SqlConnectionInfo getConnectionInfo(H2Config config) {
            String url = config.url();
            if(url != null && !url.startsWith("jdbc:h2:")) url = "jdbc:h2:" + normalizeH2Url(url);
            return new SqlConnectionInfo(
                "org.h2.Driver",
                url,
                config.username(),
                config.password(),
                new Properties()
            );
        }

        /**
         * H2 refuses file paths that are implicitly relative to the working directory
         * (such as "test" or "file:test"), but accepts explicitly relative paths ("./test").
         */
        private static String normalizeH2Url(String url) {
            if(url == null || url.isEmpty()) return url;

            String prefix = "";
            if(url.startsWith("file:")) {
                prefix = "file:";
                url = url.substring(5);
            } else if(url.startsWith("mem:") || url.startsWith("tcp:") || url.startsWith("ssl:")) {
                return url;
            }

            return prefix + (isExplicitH2Path(url) ? url : "./" + url);
        }

        private static boolean isExplicitH2Path(String path) {
            return path.startsWith("/") || path.startsWith("\\")
                    || path.startsWith("./") || path.startsWith("../")
                    || path.startsWith(".\\") || path.startsWith("..\\")
                    || path.startsWith("~/") || path.startsWith("~\\")
                    || path.contains(":/") || path.contains(":\\");
        }

        @Override
        public Serializer<H2Config> configSerializer() { return H2Config.SERIALIZER; }
    });

    public record SqliteConfig(String url) {
        public static Serializer<SqliteConfig> SERIALIZER = ObjectSerializer.create(
                Serializer.STRING.entry("url", SqliteConfig::url).acceptKey("path").acceptKey("file"),
                SqliteConfig::new
        );
    }

    public static DatabaseType<SqliteConfig> SQLITE = DatabaseType.register("sqlite", new DatabaseType<SqliteConfig>() {

        @Override
        public SqlConnectionInfo getConnectionInfo(SqliteConfig config) {
            String url = config.url();
            if(url != null && !url.startsWith("jdbc:sqlite:")) url = "jdbc:sqlite:" + url;
            return new SqlConnectionInfo(
                "org.sqlite.JDBC",
                url,
                null,
                null,
                new Properties()
            );
        }

        @Override
        public Serializer<SqliteConfig> configSerializer() { return SqliteConfig.SERIALIZER; }
    });

    public record PostgresConfig(String host, int port, String username, String password, String database) {
        public static Serializer<PostgresConfig> SERIALIZER = ObjectSerializer.create(
                Serializer.STRING.entry("host", PostgresConfig::host),
                Serializer.INT.entry("port", PostgresConfig::port).orElse(5432),
                Serializer.STRING.entry("username", PostgresConfig::username),
                Serializer.STRING.entry("password", PostgresConfig::password),
                Serializer.STRING.entry("database", PostgresConfig::database),
                PostgresConfig::new
        );

        public PostgresConfig(String host, String username, String password, String database) {
            this(host, 5432, username, password, database);
        }
    }

    public static DatabaseType<PostgresConfig> POSTGRES = DatabaseType.register("postgres", new DatabaseType<PostgresConfig>() {

        @Override
        public SqlConnectionInfo getConnectionInfo(PostgresConfig config) {
            return new SqlConnectionInfo(
                "org.postgresql.Driver",
                "jdbc:postgresql://" + config.host() + ":" + config.port() + "/" + config.database(),
                config.username(),
                config.password(),
                new Properties()
            );
        }

        @Override
        public Serializer<PostgresConfig> configSerializer() { return PostgresConfig.SERIALIZER; }
    });

}
