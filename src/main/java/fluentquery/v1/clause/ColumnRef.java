package fluentquery.v1.clause;

import java.util.List;
import static java.util.Objects.requireNonNull;

/** Selects mapped entity fields under a table alias. */
public record ColumnRef(Class<?> entityReference, String tableAlias, List<String> columnsToInclude)
        implements Clause, Aliasable {

    public ColumnRef {
        requireNonNull(entityReference, "Null entity reference. Cannot read columns.");
        requireNonNull(columnsToInclude, "Null columns to include.");
    }

    /** Creates a projection of entity fields, named by Java field name in camel or snake case. */
    public static ColumnRef of(Class<?> entityReference, String tableAlias, List<String> columnsToInclude) {
        return new ColumnRef(entityReference, tableAlias, columnsToInclude);
    }
}
