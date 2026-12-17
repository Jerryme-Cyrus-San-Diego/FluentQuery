package fluentquery.v1.clause;

import java.util.List;
import static java.util.Objects.requireNonNull;

/** Selects mapped entity fields under a table alias. */
public record Column(Class<?> entityReference, String tableAlias, List<String> columnsToInclude)
        implements Clause, Aliasable {

    public Column {
        requireNonNull(entityReference, "Null entity reference. Cannot read columns.");
        requireNonNull(columnsToInclude, "Null columns to include.");
    }

    /** Creates a projection of entity fields, named by Java field name in camel or snake case. */
    public static Column column(Class<?> entityReference, String tableAlias, List<String> columnsToInclude) {
        return new Column(entityReference, tableAlias, columnsToInclude);
    }
}
