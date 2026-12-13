package fluentquery.v1.reader;

import fluentquery.v1.clause.Clause;

public interface ClauseReader<T extends Clause> {

    String read(T clause);

}
