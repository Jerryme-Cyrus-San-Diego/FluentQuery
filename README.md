# FluentQuery

FluentQuery is an early-stage Java 21 library for building PostgreSQL `SELECT`
statements from immutable query models and entity annotations. It renders SQL
and keeps user-supplied values separate for JDBC prepared-statement binding.
Query types live in `clause`, SQL rendering in `reader`, and JDBC execution and
row mapping in `execution`.

## Requirements

- JDK 21
- Maven 3.8 or newer
- PostgreSQL JDBC driver when connecting to PostgreSQL

Build and run the test suite:

```shell
mvn test
```

## Mapping entities

Annotate entity classes and fields with `@Table` and `@Column`. Blank names
fall back to snake-case versions of their Java names.

```java
@Table(name = "people")
public class Person {
    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "age")
    private Integer age;

    @Column(name = "department_id")
    private Long departmentId;
}
```

The example `Person` entity also declares `Department` as a lazy many-to-one
relationship. Its `departmentId` scalar field maps the foreign-key column
directly. `Person2Repository` explicitly joins and projects `Department` so
the mapper can populate `Person.department` for that query.

`@Table.schema` is currently metadata only; the renderer does not qualify table
names with a schema.

## Building and preparing a query

```java
var tableReader = new TableReader(new TypeResolver());
var columnReader = new ColumnReader(new FieldResolver());
var expressionReader = new ExpressionReader(columnReader);
var queryReader = new SelectQueryReader(
        tableReader,
        columnReader,
        new JoinReader(tableReader, expressionReader),
        expressionReader
);

var query = SelectQueryBuilder.builder()
        .select(ColumnRef.of(Person.class, "p", List.of("id", "age")))
        .from(TableRef.of(Person.class, "p"))
        .where(where -> where
                .where(ColumnRef.of(Person.class, "p", List.of("age")))
                .greaterThan(18))
        .limit(50)
        .build();

try (var statement = queryReader.toPreparedStatement(connection, query);
     var results = statement.executeQuery()) {
    // Consume the JDBC ResultSet.
}
```

`toSqlFragment(query)` returns a `SqlFragment` containing SQL with `?`
placeholders and an immutable list of values in placeholder order.
`toPreparedStatement(connection, query)` creates a `PreparedStatement` and binds
each value with `setObject`. `read(query)` returns only the SQL text; it does
not include or bind the associated values and should not be used by itself for
execution.

For callback-based join conditions, use `SelectQueryBuilder.join(type, table,
expressionBuilder -> ...)`; `Join` itself is a data-only query clause.
For inclusive range checks, use `.between(lowerBound, upperBound)`; each bound
is passed separately as a prepared-statement parameter.

Membership predicates accept either a collection of values or a single-column
SELECT. Values remain bound parameters; a subquery is rendered recursively
inside the outer SQL and is not executed or materialized separately:

```java
var departmentIds = SelectQueryBuilder.builder()
        .select(ColumnRef.of(Person.class, "eligible", List.of("departmentId")))
        .from(TableRef.of(Person.class, "eligible"))
        .where(where -> where
                .where(ColumnRef.of(Person.class, "eligible", List.of("age")))
                .greaterThanOrEqualTo(18))
        .build();

var people = SelectQueryBuilder.builder()
        .select(ColumnRef.of(Person.class, "p", List.of("id", "name")))
        .from(TableRef.of(Person.class, "p"))
        .where(where -> where
                .where(ColumnRef.of(Person.class, "p", List.of("departmentId")))
                .in(departmentIds))
        .build();
```

`.notIn(...)` is also available for both forms. Empty value collections are
rejected. A subquery must project exactly one column and is currently
uncorrelated; nested membership expressions can recurse through further
SELECTs. The executor prepares and executes the final SQL once, then maps the
outer query's rows.

Comparison values are bound rather than concatenated into SQL. Table and
column names are resolved from entity metadata and quoted as PostgreSQL
identifiers. Query aliases are quoted as well. This does not replace
authorization checks or safe handling of database credentials.

## Relationship metadata and result mapping

Declare relationship key columns on a relationship field with `@JoinColumn`.
The local column is on the declaring entity; `referencedColumnName` is on the
related entity:

```java
@ManyToOne
@JoinColumn(name = "address_id", referencedColumnName = "id")
private Address address;
```

Relationship annotations default to `FetchType.LAZY`. For this project, LAZY
means the relationship is not implicitly fetched. To explicitly fetch a
to-one relationship, add a separate projection for the related entity using
the joined table alias:

```java
.select(
    ColumnRef.of(Person.class, "p", List.of("id", "name", "departmentId")),
    ColumnRef.of(Department.class, "d", List.of("id", "name", "address"))
)
```

When a SELECT contains multiple entity projections, output labels are prefixed
with their table aliases so same-named columns remain distinct. The JDBC mapper
uses the explicitly projected entity to populate matching `@ManyToOne` or
`@OneToOne` fields with `@JoinColumn`; a missing left-joined row leaves the
relationship `null`. Collection relationship hydration is not implemented.
Do not pass a relationship field such as `department` to
`ColumnRef.of(Person.class, ...)`; `ColumnRef` accepts scalar mapped fields only.

`JdbcSelectExecutor` can execute a SELECT and map each row to a mutable entity:

```java
var executor = new JdbcSelectExecutor(queryReader, new EntityRowMapper());
List<Person> people = executor.query(connection, query, Person.class);
Optional<Person> first = executor.findFirst(connection, query, Person.class);
```

Mapped entities need an accessible no-argument constructor. The mapper
instantiates them and assigns selected scalar result columns to fields using
`@Column` names (or snake-case field names). Unselected fields retain their
Java defaults, SQL `NULL` is supported for reference fields, and explicitly
projected to-one relationships are populated from joined entity projections.
Collection relationships are not hydrated.

The mapping path is exercised through `Person2Repository`: an offline JDBC
proxy test verifies the returned `Person` and joined `Department` fields, and
an integration test repeats the lookup against the configured PostgreSQL
database.

## Current scope

Implemented: annotated table/column mapping, explicit field projections,
comparison and PostgreSQL text-match expressions, logical expressions and
negation, parameterized `BETWEEN`, table joins, parameterized `LIMIT`/`OFFSET`,
collection membership and uncorrelated SELECT subqueries, scalar SELECT result
mapping, and explicitly projected to-one relationship mapping.

Not implemented or incomplete: `INSERT`, correlated subqueries, automatic
relationship join generation, collection relationship hydration, and
schema-qualified table names.

See [the class reference](docs/CLASS_REFERENCE.md) for all production and
example types, and [testing documentation](docs/TESTING.md) for the automated
test suite. Durable design decisions are recorded in
[docs/PROJECT_DECISIONS.md](docs/PROJECT_DECISIONS.md). Open
[FluentQuery.drawio](docs/FluentQuery.drawio) in
[draw.io](https://app.diagrams.net/) to view the query flow graph and the UML
class diagrams, now split across focused pages for readability.
