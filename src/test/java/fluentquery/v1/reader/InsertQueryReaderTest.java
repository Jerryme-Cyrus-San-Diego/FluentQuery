package fluentquery.v1.reader;

import fluentquery.v1.builder.InsertQueryBuilder;
import fluentquery.v1.clause.Insert;
import fluentquery.v1.clause.TableRef;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.reader.reflect.TypeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testing.Person;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InsertQueryReaderTest {

    private InsertQueryReader reader;

    @BeforeEach
    void setUp() {
        TableReader tableReader = new TableReader(new TypeResolver());
        reader = new InsertQueryReader(tableReader, new ColumnReader(new FieldResolver()));
    }

    @Test
    void rendersMappedColumnsAndReturningWithOrderedBoundValues() {
        String hostileValue = "Ada'); DROP TABLE people; --";
        Insert insert = InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(List.of("name", "departmentId"))
                .parameters(Arrays.asList(hostileValue, null))
                .returning(true)
                .build();

        SqlFragment fragment = reader.toSqlFragment(insert);

        assertEquals(
                "insert into \"people\" (\"name\", \"department_id\") values (?, ?) returning *",
                fragment.sql()
        );
        assertEquals(Arrays.asList(hostileValue, null), fragment.parameters());
        assertFalse(fragment.sql().contains(hostileValue));
    }

    @Test
    void omitsReturningAndDoesNotRenderTableAlias() {
        Insert insert = InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class, "person_alias"))
                .columns(List.of("name"))
                .parameters(List.of("Ada"))
                .build();

        SqlFragment fragment = reader.toSqlFragment(insert);

        assertEquals("insert into \"people\" (\"name\") values (?)", fragment.sql());
        assertEquals(List.of("Ada"), fragment.parameters());
    }

    @Test
    void rejectsUnknownRelationshipAndDuplicateMappedColumns() {
        Insert unknown = new Insert(TableRef.of(Person.class), List.of("missing"), List.of("x"), false);
        Insert relationship = new Insert(TableRef.of(Person.class), List.of("department"), List.of("x"), false);
        Insert duplicate = new Insert(
                TableRef.of(Person.class),
                List.of("departmentId", "department_id"),
                List.of(1L, 2L),
                false
        );

        assertThrows(IllegalArgumentException.class, () -> reader.toSqlFragment(unknown));
        assertThrows(IllegalArgumentException.class, () -> reader.toSqlFragment(relationship));
        assertThrows(IllegalArgumentException.class, () -> reader.toSqlFragment(duplicate));
    }

    @Test
    void rejectsNullQuery() {
        assertThrows(NullPointerException.class, () -> reader.toSqlFragment(null));
    }
}
