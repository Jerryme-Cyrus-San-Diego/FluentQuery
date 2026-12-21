package fluentquery.v1.clause.operators;

/** Predicate operators that require dedicated expression nodes. */
public enum PredicateOperator implements SqlOperator {
    EXISTS,
    NOT_EXISTS,
    IS_NULL
}
