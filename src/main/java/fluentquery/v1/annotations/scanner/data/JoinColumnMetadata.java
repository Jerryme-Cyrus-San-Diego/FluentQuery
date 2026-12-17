package fluentquery.v1.annotations.scanner.data;

/** Immutable local and referenced column names for a relationship. */
public record JoinColumnMetadata(String name, String referencedColumnName)
        implements AnnotationMetadata {

    public JoinColumnMetadata {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Join-column name cannot be blank");
        }
        if (referencedColumnName == null || referencedColumnName.isBlank()) {
            throw new IllegalArgumentException("Referenced column name cannot be blank");
        }
    }
}
