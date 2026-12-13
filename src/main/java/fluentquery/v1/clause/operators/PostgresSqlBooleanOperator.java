package fluentquery.v1.clause.operators;

public sealed interface PostgresSqlBooleanOperator
        permits ComparisonOperator, LogicalOperator, TextOperator, PredicateOperator {
}
