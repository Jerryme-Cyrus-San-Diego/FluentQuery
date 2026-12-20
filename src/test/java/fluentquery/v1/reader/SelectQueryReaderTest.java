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
import static org.junit.jupiter.api.Assertions.*;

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
    void rendersLimitKeywordAndBindsLimitValue() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .limit(10)
                .build();

        ParameterizedQuery rendered = reader.toParameterizedQuery(query);

        assertTrue(rendered.sql().contains("limit ?"));
        assertEquals("select \"p\".\"id\" from \"people\" as \"p\" limit ?", rendered.sql());
        assertEquals(List.of(10), rendered.parameters());
    }

    @Test
    void rendersLimitBeforeOffsetAndBindsValuesInClauseOrder() {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .limit(10)
                .offset(4)
                .build();

        ParameterizedQuery rendered = reader.toParameterizedQuery(query);

        assertEquals("select \"p\".\"id\" from \"people\" as \"p\" limit ? offset ?", rendered.sql());
        assertEquals(List.of(10, 4), rendered.parameters());
    }

    @Test
    void acceptsZeroAndMaximumPaginationValues() {
        ParameterizedQuery noPagination = reader.toParameterizedQuery(SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .build());
        ParameterizedQuery offsetOnly = reader.toParameterizedQuery(SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .offset(4)
                .build());
        ParameterizedQuery zeroPagination = reader.toParameterizedQuery(SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .limit(0)
                .offset(0)
                .build());
        ParameterizedQuery maximumPagination = reader.toParameterizedQuery(SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .limit(Integer.MAX_VALUE)
                .offset(Integer.MAX_VALUE)
                .build());

        assertEquals("select \"p\".\"id\" from \"people\" as \"p\"", noPagination.sql());
        assertTrue(noPagination.parameters().isEmpty());
        assertEquals("select \"p\".\"id\" from \"people\" as \"p\" offset ?", offsetOnly.sql());
        assertEquals(List.of(4), offsetOnly.parameters());
        assertEquals("select \"p\".\"id\" from \"people\" as \"p\" limit ? offset ?", zeroPagination.sql());
        assertEquals(List.of(0, 0), zeroPagination.parameters());
        assertEquals("select \"p\".\"id\" from \"people\" as \"p\" limit ? offset ?", maximumPagination.sql());
        assertEquals(List.of(Integer.MAX_VALUE, Integer.MAX_VALUE), maximumPagination.parameters());
    }

    @Test
    void builderRejectsNegativeLimitAndOffset() {
        assertThrows(IllegalArgumentException.class, () -> SelectQueryBuilder.builder().limit(-1));
        assertThrows(IllegalArgumentException.class, () -> SelectQueryBuilder.builder().offset(-1));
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
        assertNull(rendered.parameters().getFirst());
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
    void rendersEveryJoinTypeAndOnClauseRequirement() {
        assertJoinSql(
                JoinType.LEFT_JOIN,
                "left join",
                true
        );
        assertJoinSql(
                JoinType.RIGHT_JOIN,
                "right join",
                true
        );
        assertJoinSql(
                JoinType.NORMAL_JOIN,
                "join",
                true
        );
        assertJoinSql(
                JoinType.INNER_JOIN,
                "inner join",
                true
        );
        assertJoinSql(
                JoinType.OUTER_JOIN,
                "full outer join",
                true
        );
        assertJoinSql(JoinType.NATURAL_JOIN, "natural join", false);
        assertJoinSql(JoinType.CROSS_JOIN, "cross join", false);
    }

    private void assertJoinSql(JoinType joinType, String sqlFragment, boolean requiresOn) {
        Expression on = requiresOn
                ? new Expression.ColumnComparison(
                        column(Person.class, "p", List.of("id")),
                        fluentquery.v1.clause.operators.ComparisonOperator.EQUALS,
                        column(Person.class, "q", List.of("id"))
                )
                : null;
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id")))
                .from(table(Person.class, "p"))
                .joins(new Join(joinType, table(Person.class, "q"), on))
                .build();

        assertTrue(reader.read(query).contains(sqlFragment));
    }

    @Test
    void rendersEveryComparisonOperatorForValuesAndColumns() {
        var comparisons = java.util.Map.of(
                fluentquery.v1.clause.operators.ComparisonOperator.EQUALS, " = ",
                fluentquery.v1.clause.operators.ComparisonOperator.NOT_EQUALS, " != ",
                fluentquery.v1.clause.operators.ComparisonOperator.GREATER_THAN, " > ",
                fluentquery.v1.clause.operators.ComparisonOperator.LESS_THAN, " < ",
                fluentquery.v1.clause.operators.ComparisonOperator.GREATER_THAN_OR_EQUALS, " >= ",
                fluentquery.v1.clause.operators.ComparisonOperator.LESS_THAN_OR_EQUALS, " <= "
        );

        for (var entry : comparisons.entrySet()) {
            Expression.ColValComparison valueComparison = new Expression.ColValComparison(
                    column(Person.class, "p", List.of("age")),
                    entry.getKey(),
                    18
            );
            Select valueQuery = new Select(
                    List.of(column(Person.class, "p", List.of("id"))),
                    table(Person.class, "p"),
                    List.of(),
                    valueComparison,
                    null,
                    null,
                    null
            );
            assertTrue(reader.read(valueQuery).contains("\"age\"" + entry.getValue() + "?"));

            Expression.ColumnComparison columnComparison = new Expression.ColumnComparison(
                    column(Person.class, "p", List.of("age")),
                    entry.getKey(),
                    column(Person.class, "q", List.of("age"))
            );
            assertTrue(reader.read(new Select(
                    List.of(column(Person.class, "p", List.of("id"))),
                    table(Person.class, "p"),
                    List.of(new Join(
                            JoinType.INNER_JOIN,
                            table(Person.class, "q"),
                            columnComparison
                    )),
                    null,
                    null,
                    null,
                    null
            )).contains("\"age\"" + entry.getValue() + "\"q\".\"age\""));
        }
    }

    @Test
    void rendersEveryTextOperatorAndNegatedExpressions() {
        var textOperators = java.util.Map.of(
                fluentquery.v1.clause.operators.TextOperator.LIKE, " like ",
                fluentquery.v1.clause.operators.TextOperator.ILIKE, " ilike ",
                fluentquery.v1.clause.operators.TextOperator.SIMILAR_TO, " similar to "
        );

        for (var entry : textOperators.entrySet()) {
            ParameterizedQuery rendered = reader.toParameterizedQuery(new Select(
                    List.of(column(Person.class, "p", List.of("id"))),
                    table(Person.class, "p"),
                    List.of(),
                    new Expression.ColValComparison(
                            column(Person.class, "p", List.of("name")),
                            entry.getKey(),
                            "Ada"
                    ),
                    null,
                    null,
                    null
            ));
            assertTrue(rendered.sql().contains("\"name\"" + entry.getValue() + "?"));
            assertEquals(List.of("Ada"), rendered.parameters());
        }

        Select notQuery = new Select(
                List.of(column(Person.class, "p", List.of("id"))),
                table(Person.class, "p"),
                List.of(),
                new Expression.NotExpression(
                        new Expression.ColValComparison(
                                column(Person.class, "p", List.of("age")),
                                fluentquery.v1.clause.operators.ComparisonOperator.GREATER_THAN,
                                18
                        )
                ),
                null,
                null,
                null
        );
        assertEquals(
                "select \"p\".\"id\" from \"people\" as \"p\" "
                        + "where not (\"p\".\"age\" > ?)",
                reader.read(notQuery)
        );
    }

    @Test
    void rejectsUnsupportedPredicateOperatorsExceptBetween() {
        for (var operator : java.util.List.of(
                fluentquery.v1.clause.operators.PredicateOperator.IN,
                fluentquery.v1.clause.operators.PredicateOperator.NOT_IN,
                fluentquery.v1.clause.operators.PredicateOperator.EXISTS,
                fluentquery.v1.clause.operators.PredicateOperator.NOT_EXISTS,
                fluentquery.v1.clause.operators.PredicateOperator.IS_NULL
        )) {
            Select query = new Select(
                    List.of(column(Person.class, "p", List.of("id"))),
                    table(Person.class, "p"),
                    List.of(),
                    new Expression.ColValComparison(
                            column(Person.class, "p", List.of("id")),
                            operator,
                            1
                    ),
                    null,
                    null,
                    null
            );
            assertThrows(IllegalArgumentException.class, () -> reader.toParameterizedQuery(query));
        }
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
