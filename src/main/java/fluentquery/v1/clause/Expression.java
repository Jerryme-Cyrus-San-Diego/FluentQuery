package fluentquery.v1.clause;

import fluentquery.v1.clause.operators.ComparisonOperator;
import fluentquery.v1.clause.operators.LogicalOperator;
import fluentquery.v1.clause.operators.PostgresSqlBooleanOperator;

/** Immutable expression tree used in WHERE and JOIN ON clauses. */
public sealed interface Expression extends Clause
        permits Expression.ColValComparison, Expression.ColumnComparison, Expression.Between,
        Expression.LogicalExpression, Expression.NotExpression {

    /** Compares a mapped column to a value that is bound as a SQL parameter. */
    record ColValComparison(ColumnRef column, PostgresSqlBooleanOperator operator, Object value)
            implements Expression {}

    /** Compares two mapped columns without introducing a value parameter. */
    record ColumnComparison(ColumnRef leftColumn, ComparisonOperator operator, ColumnRef rightColumn)
            implements Expression {}

    /** Checks whether a mapped column is inclusively between two bound values. */
    record Between(ColumnRef column, Object lowerBound, Object upperBound)
            implements Expression {}

    /** Combines two expressions with AND or OR. */
    record LogicalExpression(Expression leftExpression, LogicalOperator operator, Expression rightExpression)
            implements Expression {}

    /** Negates a nested expression. */
    record NotExpression(Expression expression)
            implements Expression {}


}
