package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.Column;
import fluentquery.v1.annotations.scanner.data.ColumnMetadata;

import java.lang.reflect.Field;

public class ColumnScanner extends AbstractAnnotationScanner<ColumnMetadata, Field> {

    public static final ColumnScanner INSTANCE = new ColumnScanner();

    private ColumnScanner() {}

    @Override
    public ColumnMetadata scan(Field target) {
        Column column = target.getAnnotation(Column.class);

        return (column != null)
                ? new ColumnMetadata(column.name(), column.nullable(), column.unique())
                : null;
    }
}
