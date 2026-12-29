package dev.jwall64.mdcfg.sqlv2;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.util.Map;

public interface SqlStatement {

    PreparedStatement prepare(DatabaseType<?> type, Connection connection) throws SQLException;

    static TypeAdapter byDatabaseType(Map<String, String> statementsByType) {
        return new TypeAdapter(statementsByType);
    }

    record TypeAdapter(Map<String, String> statementsByType) implements SqlStatement {
        public PreparedStatement prepare(DatabaseType<?> type, Connection connection) throws SQLException {

            String typeId = type.id();
            if(typeId == null) throw new SQLException("Unknown database type: " + type);

            String sql = statementsByType.get(typeId);
            if(sql == null) throw new SQLException("Database type: " + type + " is unsupported for this statement");

            return connection.prepareStatement(sql);
        }
    }

}
