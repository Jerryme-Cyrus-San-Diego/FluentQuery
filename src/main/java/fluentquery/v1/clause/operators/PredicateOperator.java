package fluentquery.v1.clause.operators;

/** Predicate operators reserved for predicate expression support. */
public enum PredicateOperator implements PostgresSqlBooleanOperator {
    BETWEEN,
    IN,
    NOT_IN,
    EXISTS,
    NOT_EXISTS,
    IS_NULL
}
