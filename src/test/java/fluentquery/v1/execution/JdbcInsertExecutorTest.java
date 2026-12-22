package fluentquery.v1.execution;

import fluentquery.v1.builder.InsertQueryBuilder;
import fluentquery.v1.clause.Insert;
import fluentquery.v1.clause.TableRef;
import fluentquery.v1.execution.mapping.EntityRowMapper;
import fluentquery.v1.reader.ColumnReader;
import fluentquery.v1.reader.InsertQueryReader;
import fluentquery.v1.reader.SqlFragment;
import fluentquery.v1.reader.TableReader;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.reader.reflect.TypeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testing.Department;
import testing.Person;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JdbcInsertExecutorTest {

    private JdbcInsertExecutor executor;

    @BeforeEach
    void setUp() {
        TableReader tableReader = new TableReader(new TypeResolver());
        ColumnReader columnReader = new ColumnReader(new FieldResolver());
        executor = new JdbcInsertExecutor(
                new InsertQueryReader(tableReader, columnReader),
                new EntityRowMapper()
        );
    }

    @Test
    void executesReturningInsertAndMapsTheInsertedEntity() throws Exception {
        JdbcFixture fixture = fixture(
                new String[]{"id", "name", "age", "department_id"},
                new Object[][]{{21L, "Ada", 37, null}}
        );
        Insert insert = insert(true);

        Optional<Person> mapped = executor.execute(fixture.connection(), insert, Person.class);

        assertTrue(mapped.isPresent());
        Person person = mapped.orElseThrow();
        assertEquals(21L, fieldValue(person, "id"));
        assertEquals("Ada", fieldValue(person, "name"));
        assertEquals(37, fieldValue(person, "age"));
        assertNull(fieldValue(person, "departmentId"));
        assertNull(fieldValue(person, "department"));
        assertEquals("insert into \"people\" (\"name\", \"age\") values (?, ?) returning *",
                fixture.preparedSql[0]);
        assertEquals(List.of("Ada", 37), fixture.boundValues);
        assertEquals(1, fixture.executeQueryCalls[0]);
        assertEquals(0, fixture.executeUpdateCalls[0]);
        assertTrue(fixture.statementClosed[0]);
        assertTrue(fixture.resultSetClosed[0]);
    }

    @Test
    void executesInsertWithoutReturningAndUsesUpdateCountPath() throws Exception {
        JdbcFixture fixture = fixture(new String[0], new Object[0][]);

        Optional<Person> result = executor.execute(fixture.connection(), insert(false), Person.class);

        assertTrue(result.isEmpty());
        assertEquals(1, fixture.executeUpdateCalls[0]);
        assertEquals(0, fixture.executeQueryCalls[0]);
        assertEquals(List.of("Ada", 37), fixture.boundValues);
        assertTrue(fixture.statementClosed[0]);
        assertFalse(fixture.resultSetClosed[0]);
    }

    @Test
    void returningInsertMayReturnNoRow() throws Exception {
        JdbcFixture fixture = fixture(new String[]{"id", "name"}, new Object[0][]);

        Optional<Person> result = executor.execute(fixture.connection(), insert(true), Person.class);

        assertTrue(result.isEmpty());
        assertEquals(1, fixture.executeQueryCalls[0]);
        assertTrue(fixture.resultSetClosed[0]);
    }

    @Test
    void rejectsMultipleRowsFromSingleRowReturningInsertAndClosesResources() {
        JdbcFixture fixture = fixture(
                new String[]{"id", "name"},
                new Object[][]{{21L, "Ada"}, {22L, "Grace"}}
        );

        assertThrows(
                SQLException.class,
                () -> executor.execute(fixture.connection(), insert(true), Person.class)
        );
        assertTrue(fixture.resultSetClosed[0]);
        assertTrue(fixture.statementClosed[0]);
    }

    @Test
    void rejectsEntityTypeThatDoesNotMatchInsertTargetBeforePreparing() {
        JdbcFixture fixture = fixture(new String[0], new Object[0][]);

        assertThrows(
                IllegalArgumentException.class,
                () -> executor.execute(fixture.connection(), insert(true), Department.class)
        );
        assertNull(fixture.preparedSql[0]);
    }

    @Test
    void acceptsAnAlternativeQueryReaderImplementation() throws Exception {
        JdbcFixture fixture = fixture(new String[0], new Object[0][]);
        JdbcInsertExecutor decoupledExecutor = new JdbcInsertExecutor(
                query -> new SqlFragment("insert into people values (?, ?)", query.parameters()),
                new EntityRowMapper()
        );

        decoupledExecutor.execute(fixture.connection(), insert(false), Person.class);

        assertEquals("insert into people values (?, ?)", fixture.preparedSql[0]);
        assertEquals(List.of("Ada", 37), fixture.boundValues);
    }

    private static Insert insert(boolean returning) {
        return InsertQueryBuilder.builder()
                .table(TableRef.of(Person.class))
                .columns(List.of("name", "age"))
                .parameters(List.of("Ada", 37))
                .returning(returning)
                .build();
    }

    private static Object fieldValue(Object instance, String fieldName) throws ReflectiveOperationException {
        Field field = instance.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static JdbcFixture fixture(String[] labels, Object[][] rows) {
        boolean[] statementClosed = {false};
        boolean[] resultSetClosed = {false};
        String[] preparedSql = {null};
        int[] executeQueryCalls = {0};
        int[] executeUpdateCalls = {0};
        int[] rowIndex = {-1};
        List<Object> boundValues = new ArrayList<>();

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
                    case "next" -> ++rowIndex[0] < rows.length;
                    case "getObject" -> rows[rowIndex[0]][(int) args[0] - 1];
                    case "close" -> {
                        resultSetClosed[0] = true;
                        yield null;
                    }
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
                    case "executeQuery" -> {
                        executeQueryCalls[0]++;
                        yield resultSet;
                    }
                    case "executeUpdate" -> {
                        executeUpdateCalls[0]++;
                        yield 1;
                    }
                    case "close" -> {
                        statementClosed[0] = true;
                        yield null;
                    }
                    default -> defaultValue(method.getReturnType());
                }
        );
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("prepareStatement")) {
                        preparedSql[0] = (String) args[0];
                        return statement;
                    }
                    return defaultValue(method.getReturnType());
                }
        );
        return new JdbcFixture(
                connection, statementClosed, resultSetClosed, preparedSql,
                executeQueryCalls, executeUpdateCalls, boundValues
        );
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

    private record JdbcFixture(
            Connection connection,
            boolean[] statementClosed,
            boolean[] resultSetClosed,
            String[] preparedSql,
            int[] executeQueryCalls,
            int[] executeUpdateCalls,
            List<Object> boundValues
    ) {}
}
