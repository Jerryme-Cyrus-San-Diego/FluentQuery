package fluentquery.v1.builder;

import fluentquery.v1.clause.ColumnRef;
import fluentquery.v1.clause.Expression;
import fluentquery.v1.clause.Select;
import fluentquery.v1.clause.operators.LogicalOperator;
import fluentquery.v1.clause.operators.SqlOperator;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Collection;

import static fluentquery.v1.clause.operators.ComparisonOperator.*;
import static fluentquery.v1.clause.operators.ComparisonOperator.LESS_THAN_OR_EQUALS;

/** Fluent comparison operations for one column within an expression. */
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class ConditionBuilder {

    private final ExpressionBuilder parent;
    private final ColumnRef column;
    private final LogicalOperator operator;

    private Expression.ColValComparison forColToVal(ColumnRef column, SqlOperator operator, Object value) {
        return new Expression.ColValComparison(column, operator, (value));
    }

    public ExpressionBuilder greaterThan(Object value) {
        return complete(forColToVal(this.column, GREATER_THAN, value));
    }

    public ExpressionBuilder lessThan(Object value) {
        return complete(forColToVal(this.column, LESS_THAN, value));
    }

    public ExpressionBuilder equalTo(Object value) {
        return complete(forColToVal(this.column, EQUALS, value));
    }

    public ExpressionBuilder notEqualTo(Object value) {
        return complete(forColToVal(this.column, NOT_EQUALS, value));
    }

    public ExpressionBuilder greaterThanOrEqualTo(Object value) {
        return complete(forColToVal(this.column, GREATER_THAN_OR_EQUALS, value));
    }

    public ExpressionBuilder lessThanOrEqualTo(Object value) {
        return complete(forColToVal(this.column, LESS_THAN_OR_EQUALS, value));
    }

    public ExpressionBuilder between(Object lowerBound, Object upperBound) {
        return complete(new Expression.Between(column, lowerBound, upperBound));
    }

    /** Compares this column against bound values; an empty collection is rejected. */
    public ExpressionBuilder in(Collection<?> values) {
        return complete(new Expression.InValues(column, copyValues(values), false));
    }

    /** Excludes rows matching any of the supplied bound values. */
    public ExpressionBuilder notIn(Collection<?> values) {
        return complete(new Expression.InValues(column, copyValues(values), true));
    }

    /** Compares this column against the single-column result of a nested SELECT. */
    public ExpressionBuilder in(Select query) {
        return complete(new Expression.InSubquery(column, query, false));
    }

    /** Excludes rows matching the single-column result of a nested SELECT. */
    public ExpressionBuilder notIn(Select query) {
        return complete(new Expression.InSubquery(column, query, true));
    }

    public ExpressionBuilder notEqualToColumn(ColumnRef other) {
        return complete(new Expression.ColumnComparison(column, NOT_EQUALS, other));
    }

    public ExpressionBuilder equalToColumn(ColumnRef other) {
        return complete(new Expression.ColumnComparison(column, EQUALS, other));
    }

    public ExpressionBuilder greaterThanColumn(ColumnRef other) {
        return complete(new Expression.ColumnComparison(column, GREATER_THAN, other));
    }

    public ExpressionBuilder lessThanColumn(ColumnRef other) {
        return complete(new Expression.ColumnComparison(column, LESS_THAN, other));
    }

    public ExpressionBuilder greaterThanOrEqualToColumn(ColumnRef other) {
        return complete(new Expression.ColumnComparison(column, GREATER_THAN_OR_EQUALS, other));
    }

    public ExpressionBuilder lessThanOrEqualToColumn(ColumnRef other) {
        return complete(new Expression.ColumnComparison(column, LESS_THAN_OR_EQUALS, other));
    }

    private ExpressionBuilder complete(Expression comparison) {
        parent.append(comparison, operator);
        return parent;
    }

    private static ArrayList<Object> copyValues(Collection<?> values) {
        if (values == null) {
            throw new NullPointerException("IN values cannot be null");
        }
        return new ArrayList<>(values);
    }
}
