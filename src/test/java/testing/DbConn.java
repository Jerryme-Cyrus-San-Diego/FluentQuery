package testing;

import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Optional dotenv-based JDBC connection helper for integration tests. */
public class DbConn {

    private static final Dotenv DOTENV = Dotenv.load();

    /** Opens a new connection using DB_URL, DB_USER, and DB_PASS from .env. */
    public static Connection conn() throws SQLException {
        return DriverManager.getConnection(
                DOTENV.get("DB_URL"), DOTENV.get("DB_USER"), DOTENV.get("DB_PASS")
        );
    }

}
