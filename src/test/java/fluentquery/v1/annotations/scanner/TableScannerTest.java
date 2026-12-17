package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.Table;
import fluentquery.v1.annotations.scanner.data.TableMetadata;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Verifies extraction of table annotation metadata. */
class TableScannerTest {

    @Test
    void preservesTableNameAndSchemaSeparately() {
        TableMetadata metadata = TableScanner.INSTANCE.scan(NamespacedEntity.class);

        assertEquals(new TableMetadata("people", "public"), metadata);
    }

    /** Entity fixture with both table name and schema configured. */
    @Table(name = "people", schema = "public")
    static class NamespacedEntity {}
}
