package dev.jwall64.mdcfg.sqlv2;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import dev.jwall64.mdcfg.ConfigSection;
import dev.jwall64.mdcfg.serializer.ConfigContext;

public record SqlConnectionManager(DataSource dataSource, DatabaseType<?> type) {

    static {
        // Ensure built-in database types are registered before deserializing configs
        BuiltinDatabaseTypes.MYSQL.id();
    }

    public Connection connect() throws SQLException {
        return dataSource.getConnection();
    }

    public CompletableFuture<Connection> connectAsync() throws SQLException {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return dataSource.getConnection();
            } catch(SQLException ex) {
                throw new CompletionException(ex);
            }
        });
    }

    public static Optional<SqlConnectionManager> create(ConfigSection config) {

        return DatabaseType.PREFAB_SERIALIZER.deserialize(ConfigContext.INSTANCE, config).get().map(pf -> {

            SqlConnectionInfo info = pf.getConnectionInfo();

            if(info.driverClassName() != null) {
                try {
                    Class.forName(info.driverClassName(), true, SqlConnectionManager.class.getClassLoader());
                } catch (ClassNotFoundException ex) {
                    throw new RuntimeException(ex);
                }
            }


            HikariConfig cfg = new HikariConfig();
            cfg.setJdbcUrl(info.jdbcUrl());
            cfg.setUsername(info.username());
            cfg.setPassword(info.password());

            if(info.additionalProperties() != null) {
                cfg.setDataSourceProperties(info.additionalProperties());
            }

            cfg.setMaximumPoolSize(config.getOrDefault("max_pool_size", 10).intValue());
            cfg.setConnectionTimeout(config.getOrDefault("connection_timeout", 30000).longValue());

            return new SqlConnectionManager(new HikariDataSource(cfg), pf.type());
        });
    }
}
