package fluentquery.v1.annotations.scanner.data;

public record ColumnMetadata(
        String name, boolean nullable, boolean unique
) implements AnnotationMetadata {

    public ColumnMetadata(String name) {
        this(name, true, false);
    }

}
