package fluentquery.v1.clause;

import java.util.Objects;

/** References an entity-backed table and its SQL alias. */
public record TableRef(Class<?> classReference, String alias) implements Clause, Aliasable {

    /** Creates a table reference for an entity class and alias. */
    public static TableRef of(Class<?> classReference, String alias) {
        Objects.requireNonNull(classReference);
        return new TableRef(classReference, alias);
    }

}
