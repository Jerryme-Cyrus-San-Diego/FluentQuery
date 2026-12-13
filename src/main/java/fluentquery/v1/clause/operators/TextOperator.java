package fluentquery.v1.clause.operators;

public enum TextOperator
        implements PostgresSqlBooleanOperator {
    LIKE,
    ILIKE,
    SIMILAR_TO
}
