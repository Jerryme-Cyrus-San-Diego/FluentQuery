package fluentquery.v1.builder;

import fluentquery.v1.clause.Insert;
import fluentquery.v1.clause.TableRef;
import fluentquery.v1.exception.QueryException;
import org.junit.jupiter.api.Test;
import testing.Person;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InsertQueryBuilderTest {

    @Test
    void buildsSingleRowInsertWithReturningAndImmutableSnapshots() {
        List<String> columns = new ArrayList<>(List.of("name", "age"));
        List<Object> values = new ArrayList<>(Arrays.asList("Ada", null));

        Insert insert = InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(columns)
                .parameters(values)
                .returning(true)
                .build();
        columns.set(0, "id");
        values.set(0, "Grace");

        assertEquals(List.of("name", "age"), insert.columns());
        assertEquals(Arrays.asList("Ada", null), insert.parameters());
        assertTrue(insert.returning());
        assertNull(insert.table().alias());
        assertThrows(UnsupportedOperationException.class, () -> insert.columns().add("id"));
        assertThrows(UnsupportedOperationException.class, () -> insert.parameters().add(42));
    }

    @Test
    void requiresTargetColumnsAndValues() {
        assertThrows(QueryException.class, () -> InsertQueryBuilder.builder().build());
        assertThrows(QueryException.class, () -> InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class)).build());
        assertThrows(QueryException.class, () -> InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(List.of())
                .parameters(List.of())
                .build());
        assertThrows(QueryException.class, () -> InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(List.of("name"))
                .build());
        assertThrows(QueryException.class, () -> InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(List.of("name"))
                .parameters(List.of())
                .build());
    }

    @Test
    void rejectsMismatchedColumnsAndValues() {
        QueryException exception = assertThrows(QueryException.class, () -> InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(List.of("name", "age"))
                .parameters(List.of("Ada"))
                .build());

        assertTrue(exception.getMessage().contains("same size"));
    }

    @Test
    void rejectsNullAndBlankColumnNamesAndDirectRecordSizeMismatch() {
        assertThrows(NullPointerException.class, () -> InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(Arrays.asList((String) null))
                .parameters(List.of("Ada"))
                .build());
        assertThrows(IllegalArgumentException.class, () -> InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(List.of(" "))
                .parameters(List.of("Ada"))
                .build());
        assertThrows(IllegalArgumentException.class, () -> new Insert(
                TableRef.of(Person.class), List.of("name", "age"), List.of("Ada"), false
        ));
    }
}
