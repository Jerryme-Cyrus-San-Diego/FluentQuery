package fluentquery.v1.reader;

import fluentquery.v1.clause.Insert;
import fluentquery.v1.clause.TableRef;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static java.util.Objects.requireNonNull;

/** Renders single-row INSERT models with ordered, bound values. */
@RequiredArgsConstructor
public class InsertQueryReader implements QueryReader<Insert> {

    private final TableReader tableReader;
    private final ColumnReader columnReader;

    /** Renders the INSERT target and mapped columns, preserving their value order. */
    @Override
    public SqlFragment toSqlFragment(Insert query) {
        requireNonNull(query, "INSERT query cannot be null");

        Class<?> entityType = query.table().classReference();
        List<String> columns = new ArrayList<>(query.columns().size());
        Set<String> uniqueColumns = new HashSet<>();
        for (String column : query.columns()) {
            String rendered = columnReader.readColumnName(entityType, column);
            if (!uniqueColumns.add(rendered)) {
                throw new IllegalArgumentException("INSERT column is specified more than once: " + rendered);
            }
            columns.add(rendered);
        }

        String placeholders = String.join(", ", Collections.nCopies(columns.size(), "?"));
        StringBuilder sql = new StringBuilder("insert into ")
                .append(tableReader.read(TableRef.of(entityType)))
                .append(" (")
                .append(String.join(", ", columns))
                .append(") values (")
                .append(placeholders)
                .append(")");
        if (query.returning()) {
            sql.append(" returning *");
        }
        return new SqlFragment(sql.toString(), query.parameters());
    }
}
