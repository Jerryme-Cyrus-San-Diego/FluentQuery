package fluentquery.v1.exception;

/** Signals invalid query structure or unresolved query metadata during construction/rendering. */
public class QueryException extends RuntimeException {

    /** Creates an exception without a detail message. */
    public QueryException() {}

    /** Creates an exception with a detail message. */
    public QueryException(String message) {
        super(message);
    }
}
