package fluentquery.v1.execution;

import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.clause.Select;
import fluentquery.v1.clause.JoinType;
import fluentquery.v1.reader.ColumnReader;
import fluentquery.v1.reader.ExpressionReader;
import fluentquery.v1.reader.JoinReader;
import fluentquery.v1.reader.SelectQueryReader;
import fluentquery.v1.reader.TableReader;
import fluentquery.v1.execution.mapping.EntityRowMapper;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.reader.reflect.TypeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testing.Person;
import testing.Department;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static fluentquery.v1.clause.ColumnRef.of;
import static fluentquery.v1.clause.TableRef.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests JDBC SELECT execution using in-memory ResultSet proxies. */
class JdbcSelectExecutorTest {

    private JdbcSelectExecutor executor;

    @BeforeEach
    void setUp() {
        TableReader tableReader = new TableReader(new TypeResolver());
        ColumnReader columnReader = new ColumnReader(new FieldResolver());
        ExpressionReader expressionReader = new ExpressionReader(columnReader);
        SelectQueryReader queryReader = new SelectQueryReader(
                tableReader,
                columnReader,
                new JoinReader(tableReader, expressionReader),
                expressionReader
        );
        executor = new JdbcSelectExecutor(queryReader, new EntityRowMapper());
    }

    @Test
    void executesQueryAndMapsAllRows() throws Exception {
        JdbcFixture fixture = fixture(
                new String[]{"id", "name"},
                new Object[][]{{1L, "Ada"}, {2L, "Lin"}}
        );

        List<Person> people = executor.query(fixture.connection(), query(), Person.class);

        assertEquals(2, people.size());
        assertEquals(1L, fieldValue(people.get(0), "id"));
        assertEquals("Ada", fieldValue(people.get(0), "name"));
        assertEquals(2L, fieldValue(people.get(1), "id"));
        assertEquals("Lin", fieldValue(people.get(1), "name"));
        assertEquals(List.of(0), fixture.boundParameters());
        assertTrue(fixture.statementClosed[0]);
        assertTrue(fixture.resultSetClosed[0]);
    }

    @Test
    void executesNestedSelectAsOneParameterizedStatement() throws Exception {
        Select subquery = SelectQueryBuilder.builder()
                .select(of(Person.class, "inner", List.of("departmentId")))
                .from(of(Person.class, "inner"))
                .where(builder -> builder.where(of(Person.class, "inner", List.of("age")))
                        .greaterThan(18))
                .build();
        Select query = SelectQueryBuilder.builder()
                .select(of(Person.class, "outer", List.of("id")))
                .from(of(Person.class, "outer"))
                .where(builder -> builder.where(of(Person.class, "outer", List.of("departmentId")))
                        .in(subquery))
                .build();
        JdbcFixture fixture = fixture(new String[]{"id"}, new Object[][]{{7L}});

        List<Person> people = executor.query(fixture.connection(), query, Person.class);

        assertEquals(1, people.size());
        assertEquals(7L, fieldValue(people.getFirst(), "id"));
        assertTrue(fixture.preparedSql[0].contains("in (select \"inner\".\"department_id\""));
        assertEquals(List.of(18), fixture.boundParameters());
        assertEquals(1, fixture.prepareCalls[0]);
    }

    @Test
    void findFirstReturnsOptionalForEmptyOrNonEmptyResults() throws Exception {
        JdbcFixture fixture = fixture(
                new String[]{"id", "name"},
                new Object[][]{{9L, "Grace"}}
        );

        Optional<Person> person = executor.findFirst(fixture.connection(), query(), Person.class);

        assertTrue(person.isPresent());
        assertEquals("Grace", fieldValue(person.orElseThrow(), "name"));

        JdbcFixture emptyFixture = fixture(
                new String[]{"id", "name"},
                new Object[][]{}
        );
        assertFalse(executor.findFirst(emptyFixture.connection(), query(), Person.class).isPresent());
    }

    @Test
    void mapsExplicitlyProjectedJoinedDepartment() throws Exception {
        JdbcFixture fixture = fixture(
                new String[]{"p__id", "p__name", "p__age", "p__department_id",
                        "d__id", "d__name", "d__address"},
                new Object[][]{{1L, "Jerme", 19, 1L, 1L, "title", "malaki"}}
        );
        var joinedQuery = SelectQueryBuilder.builder()
                .select(
                        of(Person.class, "p", List.of("id", "name", "age", "departmentId")),
                        of(Department.class, "d", List.of("id", "name", "address"))
                )
                .from(of(Person.class, "p"))
                .joins(SelectQueryBuilder.join(
                        JoinType.LEFT_JOIN,
                        of(Department.class, "d"),
                        on -> on.where(of(Person.class, "p", List.of("departmentId")))
                                .equalToColumn(of(Department.class, "d", List.of("id")))
                ))
                .build();

        Person person = executor.findFirst(fixture.connection(), joinedQuery, Person.class).orElseThrow();
        Department department = (Department) fieldValue(person, "department");

        assertEquals("Jerme", fieldValue(person, "name"));
        assertEquals(1L, fieldValue(department, "id"));
        assertEquals("title", fieldValue(department, "name"));
        assertEquals("malaki", fieldValue(department, "address"));
    }

    @Test
    void leavesLeftJoinedRelationshipNullWhenNoDepartmentMatches() throws Exception {
        JdbcFixture fixture = fixture(
                new String[]{"p__id", "p__name", "p__age", "p__department_id",
                        "d__id", "d__name", "d__address"},
                new Object[][]{{31L, "John Doe", 30, null, null, null, null}}
        );
        var joinedQuery = SelectQueryBuilder.builder()
                .select(
                        of(Person.class, "p", List.of("id", "name", "age", "departmentId")),
                        of(Department.class, "d", List.of("id", "name", "address"))
                )
                .from(of(Person.class, "p"))
                .joins(SelectQueryBuilder.join(
                        JoinType.LEFT_JOIN,
                        of(Department.class, "d"),
                        on -> on.where(of(Person.class, "p", List.of("departmentId")))
                                .equalToColumn(of(Department.class, "d", List.of("id")))
                ))
                .build();

        Person person = executor.findFirst(fixture.connection(), joinedQuery, Person.class).orElseThrow();

        assertEquals("John Doe", fieldValue(person, "name"));
        assertNull(fieldValue(person, "department"));
    }

    private static Select query() {
        return SelectQueryBuilder.builder()
                .select(of(Person.class, "p", List.of("id", "name")))
                .from(of(Person.class, "p"))
                .where(where -> where.where(of(Person.class, "p", List.of("id"))).greaterThan(0))
                .build();
    }

    private static Object fieldValue(Object instance, String name) throws Exception {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static JdbcFixture fixture(String[] labels, Object[][] rows) {
        boolean[] statementClosed = {false};
        boolean[] resultSetClosed = {false};
        String[] preparedSql = {null};
        int[] prepareCalls = {0};
        List<Object> boundParameters = new ArrayList<>();
        int[] rowIndex = {-1};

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
                        boundParameters.add(args[1]);
                        yield null;
                    }
                    case "executeQuery" -> resultSet;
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
                        prepareCalls[0]++;
                        return statement;
                    }
                    return defaultValue(method.getReturnType());
                }
        );
        return new JdbcFixture(
                connection, statementClosed, resultSetClosed, preparedSql, prepareCalls, boundParameters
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
            int[] prepareCalls,
            List<Object> boundParameters
    ) {}
}
