package testing.repository;

import fluentquery.v1.reader.ColumnReader;
import fluentquery.v1.reader.ExpressionReader;
import fluentquery.v1.reader.JoinReader;
import fluentquery.v1.reader.TableReader;
import fluentquery.v1.reader.central.ParameterizedQuery;
import fluentquery.v1.reader.central.SelectQueryReader;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.reader.reflect.TypeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies the SQL and bound parameter for the database-backed person lookup. */
class Person2RepositoryTest {

    private Person2Repository repository;
    private SelectQueryReader queryReader;

    @BeforeEach
    void setUp() {
        TableReader tableReader = new TableReader(new TypeResolver());
        ColumnReader columnReader = new ColumnReader(new FieldResolver());
        ExpressionReader expressionReader = new ExpressionReader(columnReader);
        queryReader = new SelectQueryReader(
                tableReader,
                columnReader,
                new JoinReader(tableReader, expressionReader),
                expressionReader
        );
        repository = new Person2Repository(queryReader);
    }

    @Test
    void buildsPersonLookupWithDepartmentJoin() {
        ParameterizedQuery query = queryReader.toParameterizedQuery(repository.queryById(1L));

        assertEquals(
                "select \"p\".\"id\" as \"p__id\", \"p\".\"name\" as \"p__name\", "
                        + "\"p\".\"age\" as \"p__age\", \"p\".\"department_id\" as \"p__department_id\", "
                        + "\"d\".\"id\" as \"d__id\", \"d\".\"name\" as \"d__name\", "
                        + "\"d\".\"address\" as \"d__address\" from \"people\" as \"p\" "
                        + "left join \"departments\" as \"d\" "
                        + "on \"p\".\"department_id\" = \"d\".\"id\" where \"p\".\"id\" = ?",
                query.sql()
        );
        assertEquals(List.of(1L), query.parameters());
    }

    @Test
    void executesPersonLookupAndPrintsResult() {
        Optional<testing.Person> person = repository.getPersonById(1L);

        assertTrue(person.isPresent(), "Expected the connected database to contain person id 1");
        testing.Person result = person.orElseThrow();
        assertTrue(fieldValue(result, "department") instanceof testing.Department,
                "Expected the joined department to be mapped");
        System.out.println("Person query result: " + result);
    }

    private static Object fieldValue(Object instance, String name) {
        try {
            var field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(instance);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not read test entity field " + name, exception);
        }
    }
}
