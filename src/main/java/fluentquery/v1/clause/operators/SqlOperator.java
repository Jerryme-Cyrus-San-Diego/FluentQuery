package fluentquery.v1.clause.operators;

/** Neutral marker hierarchy for operators used in SQL expressions. */
public sealed interface SqlOperator
        permits ComparisonOperator, LogicalOperator, TextOperator, PredicateOperator {
}
