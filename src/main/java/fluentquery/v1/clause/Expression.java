package fluentquery.v1.clause;

import fluentquery.v1.clause.operators.ComparisonOperator;
import fluentquery.v1.clause.operators.LogicalOperator;
import fluentquery.v1.clause.operators.PostgresSqlBooleanOperator;

public sealed interface Expression extends Clause
        permits Expression.ColValComparison, Expression.ColumnComparison, Expression.LogicalExpression, Expression.NotExpression {

    record ColValComparison(Column column, PostgresSqlBooleanOperator operator, Object value)
            implements Expression {}

    record ColumnComparison(Column leftColumn, ComparisonOperator operator, Column rightColumn)
            implements Expression {}

    record LogicalExpression(Expression leftExpression, LogicalOperator operator, Expression rightExpression)
            implements Expression {}

    record NotExpression(Expression expression)
            implements Expression {}


}
