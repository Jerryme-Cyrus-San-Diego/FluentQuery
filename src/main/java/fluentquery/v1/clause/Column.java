package fluentquery.v1.clause;

import java.util.Objects;

public record Column(String columnName, String tableAlias, Class<?> entityReference) implements Clause, Aliasable {

    public Column {
        Objects.requireNonNull(entityReference, "Null entity reference.");
    }

    public static Column column(String columnName, String tableAlias, Class<?> entityReference) {
        return new Column(columnName, tableAlias, entityReference);
    }

    public static Column column(String columnName, Class<?> entityReference) {
        return new Column(columnName, null, entityReference);
    }

}
