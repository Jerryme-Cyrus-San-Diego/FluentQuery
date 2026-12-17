package fluentquery.v1.clause.operators;

/** PostgreSQL text matching operators available to expression nodes. */
public enum TextOperator
        implements PostgresSqlBooleanOperator {
    LIKE,
    ILIKE,
    SIMILAR_TO
}
