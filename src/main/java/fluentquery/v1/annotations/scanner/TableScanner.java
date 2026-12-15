package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.Table;
import fluentquery.v1.annotations.scanner.data.TableMetadata;

public class TableScanner extends AbstractAnnotationScanner<TableMetadata, Class<?>> {

    public static final TableScanner INSTANCE = new TableScanner();

    private TableScanner() {}

    @Override
    public TableMetadata scan(Class<?> target) {
        Table table = target.getAnnotation(Table.class);

        return table != null
                ? new TableMetadata(table.name(), table.name())
                : null;
    }
}
