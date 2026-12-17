package fluentquery.v1.clause.operators;

/** Boolean operators used to combine expression nodes. */
public enum LogicalOperator
        implements PostgresSqlBooleanOperator {
    AND, OR
}
