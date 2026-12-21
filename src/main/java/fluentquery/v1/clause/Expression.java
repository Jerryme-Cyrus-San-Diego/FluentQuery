package fluentquery.v1.clause;

import fluentquery.v1.clause.operators.ComparisonOperator;
import fluentquery.v1.clause.operators.LogicalOperator;
import fluentquery.v1.clause.operators.SqlOperator;
import fluentquery.v1.clause.operators.TextOperator;

/** Immutable expression tree used in WHERE and JOIN ON clauses. */
public sealed interface Expression extends Clause
        permits Expression.ColValComparison, Expression.ColumnComparison, Expression.Between,
        Expression.LogicalExpression, Expression.NotExpression {

    /**
     * Compares a mapped column to a bound value. Only comparison and text operators are valid;
     * logical operators combine expressions, and predicate operators require dedicated nodes.
     */
    record ColValComparison(ColumnRef column, SqlOperator operator, Object value)
            implements Expression {
        public ColValComparison {
            if (!(operator instanceof ComparisonOperator || operator instanceof TextOperator)) {
                throw new IllegalArgumentException(
                        "Value comparisons accept only comparison or text operators"
                );
            }
        }
    }

    /** Compares two mapped columns; only comparison operators are valid. */
    record ColumnComparison(ColumnRef leftColumn, SqlOperator operator, ColumnRef rightColumn)
            implements Expression {
        public ColumnComparison {
            if (!(operator instanceof ComparisonOperator)) {
                throw new IllegalArgumentException("Column comparisons accept only comparison operators");
            }
        }
    }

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
