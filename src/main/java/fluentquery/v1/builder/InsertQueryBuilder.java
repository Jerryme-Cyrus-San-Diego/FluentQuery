package fluentquery.v1.builder;

import fluentquery.v1.clause.Insert;
import fluentquery.v1.clause.TableRef;
import fluentquery.v1.exception.QueryException;

import java.util.List;

import static java.util.Objects.requireNonNull;

/** Fluent builder for immutable, single-row INSERT query models. */
public final class InsertQueryBuilder {

    private InsertQueryBuilder() {}

    /** Creates a builder for an INSERT query. */
    public static Builder builder() {
        return new Builder();
    }

    /** Accumulates an INSERT target, mapped fields, values, and RETURNING option. */
    public static class Builder {

        private TableRef table;
        private List<String> columns;
        private List<Object> parameters;
        private boolean returning;

        private Builder() {}

        public Builder table(TableRef table) {
            requireNonNull(table, "Null table reference");
            this.table = table;
            return this;
        }

        public Builder columns(List<String> columns) {
            requireNonNull(columns, "Null columns");
            this.columns = columns;
            return this;
        }

        public Builder parameters(List<Object> parameters) {
            requireNonNull(parameters, "Null param values");
            this.parameters = parameters;
            return this;
        }

        public Builder returning(boolean flag) {
            returning = flag;
            return this;
        }

        /** Validates and builds the immutable INSERT model. */
        public Insert build() {
            if (table == null) {
                throw new QueryException("There is no referenced table to insert rows.");
            }
            if (columns == null || columns.isEmpty()) {
                throw new QueryException("There are no selected columns to require a value.");
            }
            if (parameters == null || parameters.isEmpty()) {
                throw new QueryException("There are no values to supply the selected columns.");
            }
            if (columns.size() != parameters.size()) {
                throw new QueryException("INSERT columns and values must have the same size.");
            }

            return new Insert(table, columns, parameters, returning);
        }
    }
}
