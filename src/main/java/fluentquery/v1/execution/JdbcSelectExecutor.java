package fluentquery.v1.execution;

import fluentquery.v1.clause.Select;
import fluentquery.v1.execution.mapping.EntityRowMapper;
import fluentquery.v1.reader.ParameterizedQuery;
import fluentquery.v1.reader.SelectQueryReader;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/** Executes SELECT query models and maps rows to the requested entity type. */
public class JdbcSelectExecutor {

    private final SelectQueryReader queryReader;
    private final EntityRowMapper rowMapper;

    /** Creates an executor backed by the supplied SQL reader and entity row mapper. */
    public JdbcSelectExecutor(SelectQueryReader queryReader, EntityRowMapper rowMapper) {
        this.queryReader = requireNonNull(queryReader, "Query reader cannot be null");
        this.rowMapper = requireNonNull(rowMapper, "Row mapper cannot be null");
    }

    /** Executes a query and maps every row to an entity, closing its JDBC resources. */
    public <T> List<T> query(Connection connection, Select query, Class<T> entityType) throws SQLException {
        ParameterizedQuery rendered = queryReader.toParameterizedQuery(query);

        try (PreparedStatement statement = rendered.prepare(connection);
             ResultSet resultSet = statement.executeQuery()) {
            ArrayList<T> results = new ArrayList<>();
            while (resultSet.next()) {
                results.add(rowMapper.mapCurrentRow(resultSet, entityType, query));
            }
            return List.copyOf(results);
        }
    }

    /** Executes a query and returns its first row if present, closing its JDBC resources. */
    public <T> Optional<T> findFirst(Connection connection, Select query, Class<T> entityType) throws SQLException {
        ParameterizedQuery rendered = queryReader.toParameterizedQuery(query);
        try (PreparedStatement statement = rendered.prepare(connection);
             ResultSet resultSet = statement.executeQuery()) {
            if (!resultSet.next()) {
                return Optional.empty();
            }
            return Optional.of(rowMapper.mapCurrentRow(resultSet, entityType, query));
        }
    }
}
