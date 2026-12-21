package fluentquery.v1.clause;

import fluentquery.v1.clause.operators.ComparisonOperator;
import fluentquery.v1.clause.operators.LogicalOperator;
import fluentquery.v1.clause.operators.SqlOperator;
import fluentquery.v1.clause.operators.TextOperator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static java.util.Objects.requireNonNull;

/** Immutable expression tree used in WHERE and JOIN ON clauses. */
public sealed interface Expression extends Clause
        permits Expression.ColValComparison, Expression.ColumnComparison, Expression.Between,
        Expression.InValues, Expression.InSubquery, Expression.LogicalExpression, Expression.NotExpression {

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

    /** Tests a column against a non-empty collection of bound values. */
    record InValues(ColumnRef column, List<Object> values, boolean negated)
            implements Expression {
        public InValues {
            requireNonNull(column, "IN column cannot be null");
            requireNonNull(values, "IN values cannot be null");
            if (values.isEmpty()) {
                throw new IllegalArgumentException("IN values cannot be empty");
            }
            values = Collections.unmodifiableList(new ArrayList<>(values));
        }
    }

    /** Tests a column against the single-column result of a nested SELECT. */
    record InSubquery(ColumnRef column, Select query, boolean negated)
            implements Expression {
        public InSubquery {
            requireNonNull(column, "IN column cannot be null");
            requireNonNull(query, "IN subquery cannot be null");
        }
    }

    /** Combines two expressions with AND or OR. */
    record LogicalExpression(Expression leftExpression, LogicalOperator operator, Expression rightExpression)
            implements Expression {}

    /** Negates a nested expression. */
    record NotExpression(Expression expression)
            implements Expression {}


}
