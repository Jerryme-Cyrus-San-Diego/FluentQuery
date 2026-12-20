package fluentquery.v1.reader.central;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static java.util.Objects.requireNonNull;

/** Immutable SQL statement and ordered bind values, with a JDBC preparation helper. */
public record ParameterizedQuery(String sql, List<Object> parameters) {

    public ParameterizedQuery {
        requireNonNull(sql, "SQL cannot be null");
        parameters = Collections.unmodifiableList(new ArrayList<>(
                requireNonNull(parameters, "Parameters cannot be null")
        ));
    }

    /** Creates and binds a prepared statement using JDBC's typed object binding. */
    public PreparedStatement prepare(Connection connection) throws SQLException {
        PreparedStatement statement = requireNonNull(connection, "Connection cannot be null")
                .prepareStatement(sql);

        try {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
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
