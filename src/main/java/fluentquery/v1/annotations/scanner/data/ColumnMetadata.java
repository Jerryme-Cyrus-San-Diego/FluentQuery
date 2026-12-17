package fluentquery.v1.annotations.scanner.data;

/** Immutable column annotation values used by field resolution. */
public record ColumnMetadata(
        String name, boolean nullable, boolean unique
) implements AnnotationMetadata {

    /** Creates metadata with the annotation defaults for nullability and uniqueness. */
    public ColumnMetadata(String name) {
        this(name, true, false);
    }

}
