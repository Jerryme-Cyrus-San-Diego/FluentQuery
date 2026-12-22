package fluentquery.v1.execution;

import fluentquery.v1.clause.Insert;
import fluentquery.v1.execution.mapping.EntityRowMapper;
import fluentquery.v1.reader.QueryReader;
import fluentquery.v1.reader.SqlFragment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/** Executes single-row INSERT models, mapping the row when RETURNING is enabled. */
public class JdbcInsertExecutor {

    private final QueryReader<Insert> queryReader;
    private final EntityRowMapper rowMapper;

    /** Creates an executor backed by the supplied INSERT reader and entity mapper. */
    public JdbcInsertExecutor(QueryReader<Insert> queryReader, EntityRowMapper rowMapper) {
        this.queryReader = requireNonNull(queryReader, "Query reader cannot be null");
        this.rowMapper = requireNonNull(rowMapper, "Row mapper cannot be null");
    }

    /**
     * Executes one INSERT. Returns the inserted entity when RETURNING is enabled;
     * otherwise executes the update and returns an empty optional.
     */
    public <T> Optional<T> execute(Connection connection, Insert query, Class<T> entityType)
            throws SQLException {
        requireNonNull(connection, "Connection cannot be null");
        requireNonNull(query, "INSERT query cannot be null");
        requireNonNull(entityType, "Entity type cannot be null");
        if (query.table().classReference() != entityType) {
            throw new IllegalArgumentException("Entity type does not match the INSERT target");
        }

        SqlFragment rendered = queryReader.toSqlFragment(query);
        try (PreparedStatement statement = JdbcStatementPreparer.prepare(connection, rendered)) {
            if (!query.returning()) {
                statement.executeUpdate();
                return Optional.empty();
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                T entity = rowMapper.mapCurrentRow(resultSet, entityType);
                if (resultSet.next()) {
                    throw new SQLException("Single-row INSERT RETURNING produced more than one row");
                }
                return Optional.of(entity);
            }
        }
    }
}
