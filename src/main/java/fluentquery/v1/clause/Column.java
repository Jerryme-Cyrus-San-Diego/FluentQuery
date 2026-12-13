package fluentquery.v1.clause;

public record Column(String columnName, String tableReference) implements Clause, Aliasable {

    public static Column column(String columnName, String tableReference) {
        return new Column(columnName, tableReference);
    }
}
