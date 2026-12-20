package fluentquery.v1.clause;

/** Immutable maximum row count for a SELECT query. */
public record Limit(int limit) implements Clause {
}
