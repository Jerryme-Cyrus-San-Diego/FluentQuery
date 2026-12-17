package fluentquery.v1.reader;

import static java.util.Objects.requireNonNull;

/** Quotes a single PostgreSQL identifier and escapes embedded double quotes. */
public final class SqlIdentifier {

    private SqlIdentifier() {}

    /** Returns a quoted identifier; dots are treated as part of the name, not separators. */
    public static String quote(String identifier) {
        requireNonNull(identifier, "SQL identifier cannot be null");
        if (identifier.isBlank()) {
            throw new IllegalArgumentException("SQL identifier cannot be blank");
        }
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
