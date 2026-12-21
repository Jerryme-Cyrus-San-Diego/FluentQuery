# Testing

Tests use JUnit Jupiter and run with Maven Surefire. They are separate from the
manual console example in `src/test/java/Program.java`. Most tests do not need
a database; `Person2RepositoryTest` has an offline repository-mapping test and
an integration test that connects using local `.env` configuration.

Run all unit tests from the project root:

```shell
mvn test
```

Query models and clauses are in `fluentquery.v1.clause`; SQL readers and
parameterized query values are in `fluentquery.v1.reader`; JDBC execution and
row mapping are in `fluentquery.v1.execution` and
`fluentquery.v1.execution.mapping`. Tests follow those package boundaries.

Generate the API documentation with:

```shell
mvn javadoc:javadoc
```

The generated site is written to `target/reports/apidocs/index.html`.

The `SelectQueryReaderTest` suite checks:

- Comparison values render as `?` and remain in nested-expression order.
- JOIN `ON`, WHERE, LIMIT, and OFFSET values bind in the same order as their
  placeholders.
- Hostile-looking values do not appear in rendered SQL.
- Alias identifiers are quoted and embedded double quotes are escaped.
- SQL `NULL` values survive immutable parameter snapshots and remain bindable.
- Projection order follows the requested field order.
- Columns must match the entity type registered for their table alias.
- Predicate columns must refer to a registered table alias.
- Joins missing required `ON` expressions are rejected.
- `OUTER_JOIN` renders as PostgreSQL `FULL OUTER JOIN`.
- Empty projections, invalid comparison operators, and negative pagination are
  rejected even when query records are constructed directly.
- Pagination tests verify standalone LIMIT, LIMIT before OFFSET, placeholder
  and value ordering, zero and maximum integer values, and rejection of
  negative values by both the builder and the reader when given direct models.
- All join variants are covered: LEFT, RIGHT, NORMAL, INNER, OUTER/FULL,
  NATURAL, and CROSS. NATURAL and CROSS joins verify that no ON expression is
  emitted or accepted; ON-based joins verify the required ON expression.
- Comparison operators (`=`, `!=`, `>`, `<`, `>=`, `<=`) are covered for both
  bound values and column-to-column expressions.
- Text operators LIKE, ILIKE, and SIMILAR TO are covered with bound values;
  ILIKE and SIMILAR TO are PostgreSQL-specific.
- AND/OR logical expressions and NOT expressions are covered.
- BETWEEN is represented by its own expression node; lower and upper values
  are bound separately and in order, including null bounds and negation.
- IN and NOT IN bind collection values without interpolation, snapshot the
  collection, preserve null entries, reject empty collections, and recursively
  render subqueries in WHERE and JOIN ON. Tests cover multi-level nesting,
  NOT expressions, one-column validation, correlated-reference rejection,
  parameter ordering, hostile values, and one-statement JDBC execution.
- Logical and predicate operators are rejected at expression construction
  unless used in their dedicated expression form. EXISTS, NOT EXISTS, and
  IS NULL remain unsupported predicate operators and are covered.

`SqlFragmentTest` verifies null validation, immutable parameter snapshots,
placeholder-order binding, null connection rejection, and statement cleanup
when JDBC binding fails.
`ExpressionOperatorValidationTest` checks logical and predicate operator
rejection on both value and column comparisons.

`testing.repository.PersonRepositoryTest` exercises the API from a small
repository layer: repository methods return `SqlFragment` instances
with expected SQL and bind values. These repository tests validate query
construction only; they do not execute SQL against a database or map result
rows to entities.

`TableScannerTest` checks that table and schema annotation values are retained
separately by annotation scanning.

`EntityFieldCacheTest` checks that mapped SQL-column names are distinct from
normalized Java field names, explicit and default column naming work, static,
synthetic, relationship, and join-column-only fields are excluded, empty
entities produce empty caches, concurrent callers share cached mappings, cache
entries are reused, and returned collections cannot be modified.

`JoinColumnScannerTest`, `EntityRowMapperTest`, and `JdbcSelectExecutorTest`
verify relationship-key metadata, private no-argument construction and scalar
field assignment, explicitly projected to-one relationship mapping, absent
left-joined rows, unselected relationship fields remaining untouched, list and
optional results, SQL parameter binding, and JDBC resource closure. The JDBC
execution tests use proxies and do not require a live database.

The unit tests use JDBC dynamic proxies to capture `prepareStatement` and
`setObject` calls; they do not require a live PostgreSQL server. The
`testing.DbConn` helper opens a connection from `DB_URL`, `DB_USER`, and
`DB_PASS` values in a local `.env` file.

`Person2RepositoryTest.repositoryQueryMapsPersonAndJoinedDepartmentWithoutDatabase`
uses the real `Person2Repository` query and JDBC executor with proxy JDBC
objects. It checks the bound ID and every mapped `Person` and `Department`
field without opening a connection to PostgreSQL.

`Person2RepositoryTest.executesPersonLookupAndPrintsResult` is a separate
integration test: it connects using the `.env` values, queries person ID `1`,
asserts the scalar and joined department values, and prints the mapped entity.
It requires the database tables and sample row shown in the repository's
example schema.

`Person2RepositoryTest.executesDepartmentNameMembershipAndPrintsMatchingEntities`
filters the joined department name with `IN ('tite', 'pepe', 'bulbol')`.
`Person2RepositoryTest.executesDepartmentNameSubqueryAndPrintsMatchingEntities`
tests the equivalent `Person.departmentId IN (SELECT Department.id ...)`
query, with the department-name filter inside the subquery. Both tests verify
that only matching departments are mapped and print each resulting entity.
