package fluentquery.v1.clause;

/** Immutable table join and its optional ON expression. */
public record Join(JoinType type, TableRef table, Expression on) implements Clause {
}
