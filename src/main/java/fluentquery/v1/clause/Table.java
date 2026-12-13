package fluentquery.v1.clause;

import java.util.Objects;

public record Table(Class<?> classReference, String alias) implements Clause, Aliasable {

    public static Table table(Class<?> classReference, String alias) {
        Objects.requireNonNull(classReference);
        return new Table(classReference, alias);
    }

}
