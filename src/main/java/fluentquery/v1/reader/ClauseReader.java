package fluentquery.v1.reader;

import fluentquery.v1.clause.Clause;

/** Converts a query clause into its SQL text representation. */
public interface ClauseReader<T extends Clause> {

    /** Renders the clause; query-level readers may return placeholders without bound values. */
    String read(T clause);

}
