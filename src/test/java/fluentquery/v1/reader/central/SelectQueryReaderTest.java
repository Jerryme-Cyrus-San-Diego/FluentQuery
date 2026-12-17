package fluentquery.v1.reader.central;

import fluentquery.v1.clause.Column;
import fluentquery.v1.clause.Expression;
import fluentquery.v1.clause.Join;
import fluentquery.v1.clause.JoinType;
import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.builder.QueryException;
import fluentquery.v1.models.Select;
import fluentquery.v1.reader.ColumnReader;
import fluentquery.v1.reader.ExpressionReader;
import fluentquery.v1.reader.JoinReader;
import fluentquery.v1.reader.TableReader;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.reader.reflect.TypeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testing.Person;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static fluentquery.v1.clause.Column.column;
import static fluentquery.v1.clause.Table.table;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression tests for SQL generation and JDBC parameter binding. */
class SelectQueryReaderTest {

    private SelectQueryReader reader;

    @BeforeEach
    void setUp() {
        TableReader tableReader = new TableReader(new TypeResolver());
        ColumnReader columnReader = new ColumnReader(new FieldResolver());
        ExpressionReader expressionReader = new ExpressionReader(columnReader);
        reader = new SelectQueryReader(
                tableReader,
                columnReader,
                new JoinReader(tableReader, expressionReader),
                expressionReader
        );
    }

    @Test
    void rendersNestedExpressionPlaceholdersAndValuesInOrder() {
        String hostileValue = "x' OR 1=1 --";
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .where(builder -> builder
                        .where(column(Person.class, "p", List.of("age"))).greaterThan(18)
                        .and(column(Person.class, "p", List.of("name"))).equalTo(hostileValue)
                        .or(column(Person.class, "p", List.of("id"))).equalTo(77))
                .build();

        ParameterizedQuery rendered = reader.toParameterizedQuery(query);

        assertEquals(
                "select \"p\".\"id\" from \"people\" as \"p\" "
                        + "where ((\"p\".\"age\" > ? and \"p\".\"name\" = ?) "
                        + "or \"p\".\"id\" = ?)",
                rendered.sql()
        );
        assertEquals(List.of(18, hostileValue, 77), rendered.parameters());
        assertFalse(rendered.sql().contains(hostileValue));
    }

    @Test
    void bindsJoinWhereLimitAndOffsetValuesInPlaceholderOrder() throws Exception {
        String hostileValue = "name'); DROP TABLE people; --";
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .joins(Join.join(
                        JoinType.INNER_JOIN,
                        table(Person.class, "q"),
                        builder -> builder.where(column(Person.class, "q", List.of("age"))).greaterThan(21)
                ))
                .where(builder -> builder.where(column(Person.class, "p", List.of("name"))).equalTo(hostileValue))
                .limit(10)
                .offset(4)
                .build();

        ParameterizedQuery rendered = reader.toParameterizedQuery(query);
        List<Object> boundValues = new ArrayList<>();
        String[] preparedSql = new String[1];
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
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
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("prepareStatement")) {
                        preparedSql[0] = (String) args[0];
                        return statement;
                    }
                    return null;
                }
        );

        PreparedStatement prepared = reader.toPreparedStatement(connection, query);

        assertTrue(prepared == statement);
        assertEquals(
                "select \"p\".\"id\" from \"people\" as \"p\" "
                        + "inner join \"people\" as \"q\" on \"q\".\"age\" > ? "
                        + "where \"p\".\"name\" = ? limit ? offset ?",
                preparedSql[0]
        );
        assertEquals(List.of(21, hostileValue, 10, 4), rendered.parameters());
        assertEquals(rendered.parameters(), boundValues);
        assertFalse(preparedSql[0].contains(hostileValue));
    }

    @Test
    void preservesNullValuesInTheParameterizedQuery() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .where(builder -> builder.where(column(Person.class, "p", List.of("name"))).equalTo(null))
                .build();

        ParameterizedQuery rendered = reader.toParameterizedQuery(query);

        assertEquals("select \"p\".\"id\" from \"people\" as \"p\" "
                + "where \"p\".\"name\" = ?", rendered.sql());
        assertEquals(1, rendered.parameters().size());
        assertTrue(rendered.parameters().get(0) == null);
        assertThrows(UnsupportedOperationException.class, () -> rendered.parameters().add("change"));

        List<Object> boundValues = new ArrayList<>();
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setObject")) {
                        boundValues.add(args[1]);
                    }
                    return null;
                }
        );
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> statement
        );

        try {
            rendered.prepare(connection);
        } catch (SQLException exception) {
            throw new AssertionError(exception);
        }
        assertEquals(1, boundValues.size());
        assertTrue(boundValues.get(0) == null);
    }

    @Test
    void preservesProjectionOrder() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("name", "id")))
                .from(table(Person.class, "p"))
                .build();

        assertEquals(
                "select \"p\".\"name\", \"p\".\"id\" from \"people\" as \"p\"",
                reader.read(query)
        );
    }

    @Test
    void explainsThatRelationshipFieldsNeedASeparateEntityProjection() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(SelectQueryBuilder.builder()
                        .select(column(Person.class, "p", List.of("department")))
                        .from(table(Person.class, "p"))
                        .build())
        );

        assertTrue(exception.getMessage().contains("Select the related entity's columns"));
    }

    @Test
    void rendersOuterJoinAsFullOuterJoin() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .joins(Join.join(
                        JoinType.OUTER_JOIN,
                        table(Person.class, "q"),
                        builder -> builder
                                .where(column(Person.class, "p", List.of("id")))
                                .equalToColumn(column(Person.class, "q", List.of("id")))
                ))
                .build();

        assertTrue(reader.read(query).contains("full outer join"));
    }

    @Test
    void quotesAliasesRatherThanEmittingTheirContentsAsSql() {
        String alias = "p\" OR  TRUE --";
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, alias, List.of("id")))
                .from(table(Person.class, alias))
                .build();

        assertEquals(
                "select \"p\"\" OR  TRUE --\".\"id\" from \"people\" as \"p\"\" OR  TRUE --\"",
                reader.read(query)
        );
    }

    @Test
    void rejectsJoinsWithoutRequiredOnExpressions() {
        Select query = new Select(
                List.of(column(Person.class, "p", List.of("id"))),
                table(Person.class, "p"),
                List.of(new Join(JoinType.INNER_JOIN, table(Person.class, "q"), (Expression) null)),
                null,
                null,
                null,
                null
        );

        assertThrows(IllegalArgumentException.class, () -> reader.toParameterizedQuery(query));
    }

    @Test
    void rejectsColumnsThatDoNotMatchTheirTableAliasEntity() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "q", List.of("id")))
                .from(table(Person.class, "p"))
                .joins(Join.join(
                        JoinType.INNER_JOIN,
                        table(OtherEntity.class, "q"),
                        builder -> builder.where(column(OtherEntity.class, "q", List.of("id"))).greaterThan(0)
                ))
                .build();

        assertThrows(QueryException.class, () -> reader.toParameterizedQuery(query));
    }

    @Test
    void rejectsUnknownAliasesInPredicates() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .where(builder -> builder.where(column(Person.class, "missing", List.of("age"))).greaterThan(18))
                .build();

        assertThrows(QueryException.class, () -> reader.toParameterizedQuery(query));
    }

    @Test
    void closesPreparedStatementWhenBindingFails() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .where(builder -> builder.where(column(Person.class, "p", List.of("age"))).greaterThan(18))
                .build();
        boolean[] closed = {false};
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setObject")) {
                        throw new SQLException("binding failed");
                    }
                    if (method.getName().equals("close")) {
                        closed[0] = true;
                    }
                    return null;
                }
        );
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> statement
        );

        assertThrows(SQLException.class, () -> reader.toPreparedStatement(connection, query));
        assertTrue(closed[0]);
    }

    @Test
    void rejectsPredicateOperatorsWithoutDedicatedValueHandling() {
        Select query = new Select(
                List.of(column(Person.class, "p", List.of("id"))),
                table(Person.class, "p"),
                List.of(),
                new fluentquery.v1.clause.Expression.ColValComparison(
                        column(Person.class, "p", List.of("id")),
                        fluentquery.v1.clause.operators.PredicateOperator.IN,
                        List.of(1, 2)
                ),
                null,
                null,
                null
        );

        assertThrows(IllegalArgumentException.class, () -> reader.toParameterizedQuery(query));
    }

    @Test
    void rejectsLogicalOperatorsAsColumnValueComparisons() {
        Select query = new Select(
                List.of(column(Person.class, "p", List.of("id"))),
                table(Person.class, "p"),
                List.of(),
                new fluentquery.v1.clause.Expression.ColValComparison(
                        column(Person.class, "p", List.of("id")),
                        fluentquery.v1.clause.operators.LogicalOperator.AND,
                        1
                ),
                null,
                null,
                null
        );

        assertThrows(IllegalArgumentException.class, () -> reader.toParameterizedQuery(query));
    }

    @Test
    void rendersTextOperatorsWithBoundValues() {
        String pattern = "%Ada_%";
        Select query = new Select(
                List.of(column(Person.class, "p", List.of("id"))),
                table(Person.class, "p"),
                List.of(),
                new fluentquery.v1.clause.Expression.ColValComparison(
                        column(Person.class, "p", List.of("name")),
                        fluentquery.v1.clause.operators.TextOperator.ILIKE,
                        pattern
                ),
                null,
                null,
                null
        );

        ParameterizedQuery rendered = reader.toParameterizedQuery(query);

        assertEquals(
                "select \"p\".\"id\" from \"people\" as \"p\" where \"p\".\"name\" ilike ?",
                rendered.sql()
        );
        assertEquals(List.of(pattern), rendered.parameters());
    }

    @Test
    void rejectsEmptyProjectionAndNegativePaginationInDirectModels() {
        Select emptyProjection = new Select(
                List.of(column(Person.class, "p", List.of())),
                table(Person.class, "p"),
                List.of(),
                null,
                null,
                null,
                null
        );
        Select negativeLimit = new Select(
                List.of(column(Person.class, "p", List.of("id"))),
                table(Person.class, "p"),
                List.of(),
                null,
                new fluentquery.v1.clause.Limit(-1),
                null,
                null
        );
        Select negativeOffset = new Select(
                List.of(column(Person.class, "p", List.of("id"))),
                table(Person.class, "p"),
                List.of(),
                null,
                null,
                new fluentquery.v1.clause.Offset(-1),
                null
        );

        assertThrows(IllegalArgumentException.class, () -> reader.toParameterizedQuery(emptyProjection));
        assertThrows(QueryException.class, () -> reader.toParameterizedQuery(negativeLimit));
        assertThrows(QueryException.class, () -> reader.toParameterizedQuery(negativeOffset));
    }

    /** Separate entity mapping used to verify table-alias type validation. */
    @fluentquery.v1.annotations.Table(name = "other_entities")
    static class OtherEntity {
        @fluentquery.v1.annotations.Column(name = "other_id")
        private Long id;
    }
}
