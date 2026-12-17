package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.Table;
import fluentquery.v1.annotations.scanner.data.TableMetadata;

/** Extracts {@link fluentquery.v1.annotations.Table} metadata from entity classes. */
public class TableScanner extends AbstractAnnotationScanner<TableMetadata, Class<?>> {

    /** Singleton scanner for table annotations. */
    public static final TableScanner INSTANCE = new TableScanner();

    private TableScanner() {}

    /** Reads the configured table metadata, or returns {@code null} when unannotated. */
    @Override
    public TableMetadata scan(Class<?> target) {
        Table table = target.getAnnotation(Table.class);

        return table != null
                ? new TableMetadata(table.name(), table.schema())
                : null;
    }
}
