package fluentquery.v1.clause;

/** Immutable row-count offset for a SELECT query. */
public record Limit(int limit) implements Clause {
}
