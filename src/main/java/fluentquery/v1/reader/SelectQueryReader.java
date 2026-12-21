package fluentquery.v1.reader;

import fluentquery.v1.clause.ColumnRef;
import fluentquery.v1.clause.Expression;
import fluentquery.v1.clause.Join;
import fluentquery.v1.clause.Select;
import fluentquery.v1.exception.QueryException;
import fluentquery.v1.utils.TextUtils;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import static java.util.Objects.requireNonNull;

/** Converts SELECT models into PostgreSQL SQL and values in placeholder order. */
@RequiredArgsConstructor
public class SelectQueryReader implements QueryReader<Select> {

    private final TableReader tableReader;
    private final ColumnReader columnReader;
    private final JoinReader joinReader;
    private final ExpressionReader expressionReader;

    /** Renders projection, source, joins, predicates, and pagination. */
    @Override
    public SqlFragment toSqlFragment(Select query) {
        requireNonNull(query, "Query cannot be null");
        requireNonNull(query.from(), "SELECT query must include a FROM table");
        Map<String, Class<?>> aliases = new HashMap<>();
        List<Object> parameters = new ArrayList<>();

        registerAlias(query.from().alias(), query.from().classReference(), aliases);

        List<Join> joins = query.joins();
        if (joins != null && !joins.isEmpty()) {
            for (Join join : joins) {
                requireNonNull(join, "Join cannot be null");
                requireNonNull(join.table(), "Joined table cannot be null");
                registerAlias(join.table().alias(), join.table().classReference(), aliases);
                if (join.on() != null) {
                    validateExpression(join.on(), aliases);
                }
            }
        }

        if (query.columns().isEmpty()) {
            throw new QueryException("SELECT query must include at least one column");
        }

        StringJoiner selectedColumns = new StringJoiner(", ");
        // Multiple entity projections need distinct labels so the row mapper can route each column.
        boolean labelProjections = query.columns().size() > 1;
        for (ColumnRef column : query.columns()) {
            requireNonNull(column, "Selected column cannot be null");
            validateColumn(column, aliases);
            selectedColumns.add(labelProjections
                    ? columnReader.readAliased(column)
                    : columnReader.read(column));
        }

        StringBuilder sql = new StringBuilder("select ")
                .append(selectedColumns)
                .append(" from ")
                .append(tableReader.read(query.from()));

        if (joins != null) {
            for (Join join : joins) {
                SqlFragment joinFragment = joinReader.readParameterized(join, this::toSqlFragment);
                sql.append(joinFragment.sql());
                parameters.addAll(joinFragment.parameters());
            }
        }

        if (query.where() != null) {
            validateExpression(query.where(), aliases);
            SqlFragment where = expressionReader.readParameterized(query.where(), this::toSqlFragment);
            sql.append(" where ").append(where.sql());
            parameters.addAll(where.parameters());
        }

        if (query.limit() != null) {
            if (query.limit().limit() < 0) {
                throw new QueryException("Limit cannot be negative");
            }
            sql.append(" limit ?");
            parameters.add(query.limit().limit());
        }

        if (query.offset() != null) {
            if (query.offset().offset() < 0) {
                throw new QueryException("Offset cannot be negative");
            }
            sql.append(" offset ?");
            parameters.add(query.offset().offset());
        }

        return new SqlFragment(sql.toString().trim(), parameters);
    }

    /** Returns formatted SQL for readable console output. */
    @Override
    public String read(Select query) {
        return TextUtils.formatQuery(toSqlFragment(query).sql());
    }

    private void registerAlias(String alias, Class<?> entityClass, Map<String, Class<?>> aliases) {
        requireNonNull(entityClass, "Table entity class cannot be null");
        if (alias == null || alias.isBlank()) {
            throw new QueryException("Table aliases must not be null or blank");
        }
        if (aliases.putIfAbsent(alias, entityClass) != null) {
            throw new QueryException("Duplicated alias: " + alias);
        }
    }

    private void validateExpression(Expression expression, Map<String, Class<?>> aliases) {
        switch (expression) {
            case Expression.ColValComparison comparison -> validateColumn(comparison.column(), aliases);
            case Expression.ColumnComparison comparison -> {
                validateColumn(comparison.leftColumn(), aliases);
                validateColumn(comparison.rightColumn(), aliases);
            }
            case Expression.Between between -> validateColumn(between.column(), aliases);
            case Expression.InValues in -> validateColumn(in.column(), aliases);
            case Expression.InSubquery in -> {
                validateColumn(in.column(), aliases);
                validateSingleColumnProjection(in.query());
            }
            case Expression.LogicalExpression logical -> {
                validateExpression(logical.leftExpression(), aliases);
                validateExpression(logical.rightExpression(), aliases);
            }
            case Expression.NotExpression not -> validateExpression(not.expression(), aliases);
        }
    }

    private void validateSingleColumnProjection(Select query) {
        int selectedColumnCount = 0;
        for (ColumnRef column : query.columns()) {
            requireNonNull(column, "Subquery selected column cannot be null");
            selectedColumnCount += column.columnsToInclude().size();
        }
        if (selectedColumnCount != 1) {
            throw new QueryException("IN subquery must select exactly one column");
        }
    }

    private void validateColumn(ColumnRef column, Map<String, Class<?>> aliases) {
        requireNonNull(column, "Expression column cannot be null");
        Class<?> tableClass = aliases.get(column.tableAlias());
        if (tableClass == null) {
            throw new QueryException("Table reference does not exist: " + column.tableAlias());
        }
        if (tableClass != column.entityReference()) {
            throw new QueryException("Column entity does not match table alias: " + column.tableAlias());
        }
    }
}
