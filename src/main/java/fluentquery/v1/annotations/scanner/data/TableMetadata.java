package fluentquery.v1.annotations.scanner.data;

public record TableMetadata(
        String name, String schema
) implements AnnotationMetadata {
}
