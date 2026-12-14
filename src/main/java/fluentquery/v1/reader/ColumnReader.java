package fluentquery.v1.reader;

import fluentquery.v1.clause.Column;

import static java.util.Objects.requireNonNull;

public class ColumnReader implements ClauseReader<Column> {

    /**
     * You may think that by passing a table here, the table will be the one to be
     * queried or processed. Nope, it will its fields or especially @Column annotated
     * fields!
     * @param clause the table
     * @return built query
     */
    @Override
    public String read(Column clause) {
        StringBuilder columns = new StringBuilder();

        /*
        TODO: Centralize field mapping to its respective table, so that we could reduce
              column instantiation via column(columnName, entityReference, tableAlias)
              just to column(columnName, tableAlias)
              Like, we smartly map the column to its table by the tableAlias.
              I am certain that mapping won't happen here, but rather it'll happen
              to something like a SelectQueryReader, where we have access to the tables.
         */

        requireNonNull(clause.columnName());

        if (clause.tableAlias() != null && !clause.tableAlias().isBlank()) {
            columns.append(clause.tableAlias()).append('.');
        }

        return columns.append(clause.columnName()).toString();
    }
}
