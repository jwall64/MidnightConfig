import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Comparator;
import java.util.stream.Stream;

import javax.sql.DataSource;

import org.junit.jupiter.api.Assertions;

import com.zaxxer.hikari.HikariDataSource;

import dev.jwall64.mdcfg.sqlv2.SqlConnectionInfo;
import dev.jwall64.mdcfg.sqlv2.SqlConnectionManager;

final class TestUtil {

    private TestUtil() {}

    /** Creates a temporary directory relative to the test working directory. */
    static Path relativeTempDir() throws IOException {
        return Files.createTempDirectory(Path.of("."), "sqlv2-test-");
    }

    static void deleteRecursively(Path path) throws IOException {
        if(path == null || !Files.exists(path)) return;
        try(Stream<Path> paths = Files.walk(path)) {
            for(Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        }
    }

    static void assertConnectable(SqlConnectionInfo info) {
        try(Connection conn = DriverManager.getConnection(info.jdbcUrl(), info.username(), info.password())) {
            assertQuery(conn);
        } catch(Exception ex) {
            Assertions.fail(ex);
        }
    }

    static void assertQuery(Connection conn) throws SQLException {
        try(Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT 1")) {
            Assertions.assertFalse(conn.isClosed());
            Assertions.assertTrue(rs.next());
            Assertions.assertEquals(1, rs.getInt(1));
        }
    }

    static void closeDataSource(SqlConnectionManager manager) {
        DataSource ds = manager.dataSource();
        if(ds instanceof HikariDataSource) ((HikariDataSource) ds).close();
        else if(ds instanceof AutoCloseable) {
            try { ((AutoCloseable) ds).close(); } catch(Exception ex) { throw new RuntimeException(ex); }
        }
    }

}
