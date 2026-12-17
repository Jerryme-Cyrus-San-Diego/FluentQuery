package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.Column;
import fluentquery.v1.annotations.scanner.data.ColumnMetadata;

import java.lang.reflect.Field;

/** Extracts {@link fluentquery.v1.annotations.Column} metadata from entity fields. */
public class ColumnScanner extends AbstractAnnotationScanner<ColumnMetadata, Field> {

    /** Singleton scanner for column annotations. */
    public static final ColumnScanner INSTANCE = new ColumnScanner();

    private ColumnScanner() {}

    /** Reads column name, nullability, and uniqueness metadata from a field. */
    @Override
    public ColumnMetadata scan(Field target) {
        Column column = target.getAnnotation(Column.class);

        return (column != null)
                ? new ColumnMetadata(column.name(), column.nullable(), column.unique())
                : null;
    }
}
