package fluentquery.v1.clause.operators;

/** Marker hierarchy for PostgreSQL boolean-expression operators. */
public sealed interface PostgresSqlBooleanOperator
        permits ComparisonOperator, LogicalOperator, TextOperator, PredicateOperator {
}
