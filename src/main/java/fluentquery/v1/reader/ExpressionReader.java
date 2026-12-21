package fluentquery.v1.reader;

import fluentquery.v1.clause.Expression;
import fluentquery.v1.clause.operators.*;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.requireNonNull;

/** Renders expression trees and collects comparison values in placeholder order. */
@RequiredArgsConstructor
public class ExpressionReader implements ClauseReader<Expression> {

    private final ColumnReader columnReader;

    private void appendExpression(Expression expression, StringBuilder sql, List<Object> parameters) {
        switch (expression) {
            case Expression.ColValComparison c -> appendColValComp(c, sql, parameters);
            case Expression.ColumnComparison c -> appendColumnComp(c, sql);
            case Expression.Between c -> appendBetween(c, sql, parameters);
            case Expression.LogicalExpression  c -> {
                sql.append("(");
                appendExpression(c.leftExpression(), sql, parameters);
                sql.append(appropriateLogicalOperator(c.operator()));
                appendExpression(c.rightExpression(), sql, parameters);
                sql.append(")");
            }
            case Expression.NotExpression c -> {
                sql.append("not (");
                appendExpression(c.expression(), sql, parameters);
                sql.append(")");
            }
            default -> throw new IllegalStateException("Unexpected value: " + expression);
        }
    }

    private void appendColumnComp(Expression.ColumnComparison column, StringBuilder sb) {
        sb.append(columnReader.read(column.leftColumn()));
        sb.append(appropriateOperator(column.operator()));
        sb.append(columnReader.read(column.rightColumn()));
    }

    private void appendBetween(Expression.Between between, StringBuilder sql, List<Object> parameters) {
        sql.append(columnReader.read(between.column())).append(" between ? and ?");
        parameters.add(between.lowerBound());
        parameters.add(between.upperBound());
    }

    private void appendColValComp(Expression.ColValComparison colVal, StringBuilder sb, List<Object> parameters) {
        if (!(colVal.operator() instanceof ComparisonOperator || colVal.operator() instanceof TextOperator)) {
            throw new IllegalArgumentException("Value comparisons require a comparison or text operator");
        }
        sb.append(columnReader.read(colVal.column()));
        sb.append(appropriateOperator(colVal.operator()));
        sb.append("?");
        parameters.add(colVal.value());
    }

    private String appropriateLogicalOperator(LogicalOperator operator) {
        return switch (operator) {
            case OR  -> " or ";
            case AND -> " and ";
        };
    }

    private String appropriateTextOperator(TextOperator operator) {
        return switch (operator) {
            case LIKE       -> " like ";
            case ILIKE      -> " ilike ";
            case SIMILAR_TO -> " similar to ";
        };
    }

    private String appropriateComparisonOperator(ComparisonOperator operator) {
        return switch (operator) {
            case EQUALS                 -> " = ";
            case NOT_EQUALS             -> " != ";
            case GREATER_THAN           -> " > ";
            case LESS_THAN              -> " < ";
            case GREATER_THAN_OR_EQUALS -> " >= ";
            case LESS_THAN_OR_EQUALS    -> " <= ";
        };
    }

    private String appropriateOperator(PostgresSqlBooleanOperator operator) {
        return switch (operator) {
            case LogicalOperator    oper -> appropriateLogicalOperator(oper);
            case TextOperator       oper -> appropriateTextOperator(oper);
            case ComparisonOperator oper -> appropriateComparisonOperator(oper);
            case PredicateOperator ignored ->
                    throw new IllegalArgumentException("Predicate operators require dedicated expression support");
        };
    }

    /** Renders an expression with its WHERE or ON prefix (SQL text only). */
    public String read(Expression clause, ClauseWithExpression exp) {
        requireNonNull(exp);
        requireNonNull(clause);
        String reflected = read(clause);

        return switch (exp) {
            case ON_CLAUSE    -> new StringBuilder(reflected).insert(0, " on ").toString();
            case WHERE_CLAUSE -> new StringBuilder(reflected).insert(0, " where ").toString();
        };
    }

    /** Renders the expression SQL, using placeholders for all value comparisons. */
    @Override
    public String read(Expression clause) {
        return readParameterized(clause).sql();
    }

    /** Renders SQL and returns its values separately, ordered by placeholder position. */
    public SqlFragment readParameterized(Expression clause) {
        requireNonNull(clause);
        StringBuilder sql = new StringBuilder();
        List<Object> parameters = new ArrayList<>();
        appendExpression(clause, sql, parameters);
        return new SqlFragment(sql.toString(), parameters);
    }
}
