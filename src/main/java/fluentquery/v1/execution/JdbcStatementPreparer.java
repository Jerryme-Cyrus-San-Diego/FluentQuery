package fluentquery.v1.execution;

import fluentquery.v1.reader.SqlFragment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import static java.util.Objects.requireNonNull;

/** Prepares JDBC statements and binds the ordered values from rendered SQL. */
public final class JdbcStatementPreparer {

    private JdbcStatementPreparer() {}

    /** Creates a statement and binds its fragment values using {@code setObject}. */
    public static PreparedStatement prepare(Connection connection, SqlFragment fragment)
            throws SQLException {
        requireNonNull(fragment, "SQL fragment cannot be null");
        PreparedStatement statement = requireNonNull(connection, "Connection cannot be null")
                .prepareStatement(fragment.sql());

        try {
            for (int index = 0; index < fragment.parameters().size(); index++) {
                statement.setObject(index + 1, fragment.parameters().get(index));
            }
            return statement;
        } catch (SQLException | RuntimeException exception) {
            try {
                statement.close();
            } catch (SQLException closeException) {
                exception.addSuppressed(closeException);
            }
            throw exception;
        }
    }
}
