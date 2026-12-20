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

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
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
        assertEquals(1L, fieldValue(result, "id"));
        assertEquals("jerme", fieldValue(result, "name"));
        assertEquals(19, fieldValue(result, "age"));
        assertEquals(1L, fieldValue(result, "departmentId"));
        testing.Department department = (testing.Department) fieldValue(result, "department");
        assertTrue(department != null, "Expected the joined department to be mapped");
        assertEquals(1L, fieldValue(department, "id"));
        assertEquals("tite", fieldValue(department, "name"));
        assertEquals("malaki", fieldValue(department, "address"));
        System.out.println("Person query result: " + result);
    }

    @Test
    void repositoryQueryMapsPersonAndJoinedDepartmentWithoutDatabase() throws Exception {
        String[] labels = {
                "p__id", "p__name", "p__age", "p__department_id",
                "d__id", "d__name", "d__address"
        };
        Object[] values = {1L, "jerme", 19, 1L, 1L, "tite", "malaki"};
        int[] rowIndex = {-1};
        List<Object> boundValues = new java.util.ArrayList<>();

        ResultSetMetaData metadata = (ResultSetMetaData) Proxy.newProxyInstance(
                ResultSetMetaData.class.getClassLoader(),
                new Class<?>[]{ResultSetMetaData.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getColumnCount" -> labels.length;
                    case "getColumnLabel", "getColumnName" -> labels[(int) args[0] - 1];
                    default -> defaultValue(method.getReturnType());
                }
        );
        ResultSet resultSet = (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMetaData" -> metadata;
                    case "next" -> ++rowIndex[0] == 0;
                    case "getObject" -> values[(int) args[0] - 1];
                    case "close" -> null;
                    default -> defaultValue(method.getReturnType());
                }
        );
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "setObject" -> {
                        boundValues.add(args[1]);
                        yield null;
                    }
                    case "executeQuery" -> resultSet;
                    case "close" -> null;
                    default -> defaultValue(method.getReturnType());
                }
        );
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> method.getName().equals("prepareStatement")
                        ? statement
                        : defaultValue(method.getReturnType())
        );

        testing.Person result = repository.getPersonById(connection, 1L).orElseThrow();

        assertEquals(List.of(1L), boundValues);
        assertEquals(1L, fieldValue(result, "id"));
        assertEquals("jerme", fieldValue(result, "name"));
        assertEquals(19, fieldValue(result, "age"));
        assertEquals(1L, fieldValue(result, "departmentId"));
        testing.Department department = (testing.Department) fieldValue(result, "department");
        assertTrue(department != null, "Expected the joined department to be mapped");
        assertEquals(1L, fieldValue(department, "id"));
        assertEquals("tite", fieldValue(department, "name"));
        assertEquals("malaki", fieldValue(department, "address"));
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

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        if (type == char.class) return '\0';
        return null;
    }
}
