package fluentquery.v1.clause;

/** Immutable row offset for a SELECT query. */
public record Offset(int offset) implements Clause {
}
