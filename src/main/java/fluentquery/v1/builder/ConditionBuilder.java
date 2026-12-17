package fluentquery.v1.builder;

import fluentquery.v1.clause.Column;
import fluentquery.v1.clause.Expression;
import fluentquery.v1.clause.operators.LogicalOperator;
import fluentquery.v1.clause.operators.PostgresSqlBooleanOperator;
import lombok.RequiredArgsConstructor;

import static fluentquery.v1.clause.operators.ComparisonOperator.*;
import static fluentquery.v1.clause.operators.ComparisonOperator.LESS_THAN_OR_EQUALS;

/** Fluent comparison operations for one column within an expression. */
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class ConditionBuilder {

    private final ExpressionBuilder parent;
    private final Column column;
    private final LogicalOperator operator;

    private Expression.ColValComparison forColToVal(Column column, PostgresSqlBooleanOperator operator, Object value) {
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

    public ExpressionBuilder notEqualToColumn(Column other) {
        return complete(new Expression.ColumnComparison(column, NOT_EQUALS, other));
    }

    public ExpressionBuilder equalToColumn(Column other) {
        return complete(new Expression.ColumnComparison(column, EQUALS, other));
    }

    public ExpressionBuilder greaterThanColumn(Column other) {
        return complete(new Expression.ColumnComparison(column, GREATER_THAN, other));
    }

    public ExpressionBuilder lessThanColumn(Column other) {
        return complete(new Expression.ColumnComparison(column, LESS_THAN, other));
    }

    public ExpressionBuilder greaterThanOrEqualToColumn(Column other) {
        return complete(new Expression.ColumnComparison(column, GREATER_THAN_OR_EQUALS, other));
    }

    public ExpressionBuilder lessThanOrEqualToColumn(Column other) {
        return complete(new Expression.ColumnComparison(column, LESS_THAN_OR_EQUALS, other));
    }

    private ExpressionBuilder complete(Expression comparison) {
        parent.append(comparison, operator);
        return parent;
    }
}
