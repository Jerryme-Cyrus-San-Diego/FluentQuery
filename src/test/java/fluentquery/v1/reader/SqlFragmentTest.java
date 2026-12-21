package fluentquery.v1.reader;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqlFragmentTest {

    @Test
    void validatesSqlAndParameters() {
        assertEquals("SQL cannot be null", assertThrows(
                NullPointerException.class,
                () -> new SqlFragment(null, List.of())
        ).getMessage());
        assertEquals("Parameters cannot be null", assertThrows(
                NullPointerException.class,
                () -> new SqlFragment("select ?", null)
        ).getMessage());
    }

    @Test
    void snapshotsParametersAndPreservesNullValues() {
        List<Object> parameters = new ArrayList<>(java.util.Arrays.asList("Ada", null));
        SqlFragment fragment = new SqlFragment("select ?, ?", parameters);
        parameters.set(0, "Grace");

        assertEquals(java.util.Arrays.asList("Ada", null), fragment.parameters());
        assertThrows(UnsupportedOperationException.class, () -> fragment.parameters().add(3));
    }

    @Test
    void preparesAndBindsValuesInPlaceholderOrder() throws SQLException {
        List<Object> boundValues = new ArrayList<>();
        String[] preparedSql = new String[1];
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[] {PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setObject")) {
                        assertEquals(boundValues.size() + 1, args[0]);
                        boundValues.add(args[1]);
                    }
                    return null;
                }
        );
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("prepareStatement")) {
                        preparedSql[0] = (String) args[0];
                        return statement;
                    }
                    return null;
                }
        );

        PreparedStatement prepared = new SqlFragment(
                "select * from people where name = ? and age > ?",
                List.of("Ada", 18)
        ).prepare(connection);

        assertSame(statement, prepared);
        assertEquals("select * from people where name = ? and age > ?", preparedSql[0]);
        assertEquals(List.of("Ada", 18), boundValues);
    }

    @Test
    void rejectsNullConnection() {
        SqlFragment fragment = new SqlFragment("select 1", List.of());

        assertEquals("Connection cannot be null", assertThrows(
                NullPointerException.class,
                () -> fragment.prepare(null)
        ).getMessage());
    }

    @Test
    void closesStatementAndPreservesBindFailure() {
        SQLException bindFailure = new SQLException("bind failed");
        SQLException closeFailure = new SQLException("close failed");
        boolean[] closed = {false};
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[] {PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setObject")) {
                        throw bindFailure;
                    }
                    if (method.getName().equals("close")) {
                        closed[0] = true;
                        throw closeFailure;
                    }
                    return null;
                }
        );
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class},
                (proxy, method, args) -> method.getName().equals("prepareStatement") ? statement : null
        );

        SQLException thrown = assertThrows(
                SQLException.class,
                () -> new SqlFragment("select ?", List.of(1)).prepare(connection)
        );

        assertSame(bindFailure, thrown);
        assertTrue(closed[0]);
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
    }
}
