package fluentquery.v1.clause.operators;

/**
 * SQL text matching operators available to expression nodes.
 * ILIKE and SIMILAR_TO are PostgreSQL-specific.
 */
public enum TextOperator
        implements SqlOperator {
    LIKE,
    ILIKE,
    SIMILAR_TO
}
