package fluentquery.v1.clause.operators;

/** Relational operators supported by expression builders. */
public enum ComparisonOperator
        implements PostgresSqlBooleanOperator {
    GREATER_THAN,
    LESS_THAN,
    EQUALS,
    NOT_EQUALS,
    GREATER_THAN_OR_EQUALS,
    LESS_THAN_OR_EQUALS
}
