package fluentquery.v1.annotations.scanner.data;

/** Immutable table name and schema metadata extracted from an entity annotation. */
public record TableMetadata(
        String name, String schema
) implements AnnotationMetadata {
}
