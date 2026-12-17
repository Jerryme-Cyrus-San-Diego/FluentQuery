package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.JoinColumn;
import fluentquery.v1.annotations.Table;
import fluentquery.v1.annotations.cardinality.FetchType;
import fluentquery.v1.annotations.cardinality.ManyToOne;
import fluentquery.v1.annotations.scanner.data.JoinColumnMetadata;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Verifies relationship join-column metadata and the default lazy fetch policy. */
class JoinColumnScannerTest {

    @Test
    void scansJoinColumnsAndDefaultsRelationshipsToLazy() throws Exception {
        Field field = RelationshipEntity.class.getDeclaredField("related");

        JoinColumnMetadata metadata = JoinColumnScanner.INSTANCE.provideMetadata(field);

        assertEquals(new JoinColumnMetadata("related_id", "id"), metadata);
        assertEquals(FetchType.LAZY, field.getAnnotation(ManyToOne.class).fetch());
        assertNotNull(RelatedEntity.class.getAnnotation(Table.class));
    }

    @Test
    void rejectsBlankJoinColumnNames() {
        assertThrows(IllegalArgumentException.class, () -> new JoinColumnMetadata("", "id"));
        assertThrows(IllegalArgumentException.class, () -> new JoinColumnMetadata("related_id", " "));
    }

    @Table(name = "relationship_entities")
    static class RelationshipEntity {
        @ManyToOne
        @JoinColumn(name = "related_id", referencedColumnName = "id")
        private RelatedEntity related;
    }

    @Table(name = "related_entities")
    static class RelatedEntity {}
}
