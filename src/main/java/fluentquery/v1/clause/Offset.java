package fluentquery.v1.clause;

/** Immutable number of rows to skip in a SELECT query. */
public record Offset(int offset) implements Clause {
}
