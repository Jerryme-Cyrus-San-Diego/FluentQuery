package fluentquery.v1.reader.central;

import fluentquery.v1.models.Query;
import fluentquery.v1.reader.ClauseReader;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Renders a top-level query into SQL and its ordered JDBC parameters. */
public interface QueryReader<T extends Query> extends ClauseReader<T> {

    /** Returns SQL text and the ordered values for all placeholders. */
    ParameterizedQuery toParameterizedQuery(T query);

    /** Returns SQL text only; use {@link #toParameterizedQuery(Query)} for execution. */
    @Override
    default String read(T query) {
        return toParameterizedQuery(query).sql();
    }

    /** Prepares and binds this query on the supplied JDBC connection. */
    default PreparedStatement toPreparedStatement(Connection connection, T query) throws SQLException {
        return toParameterizedQuery(query).prepare(connection);
    }

}
