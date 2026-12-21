# Class and type reference

See [FluentQuery.drawio](FluentQuery.drawio) for the query flow graph and
structural UML class diagrams split by subsystem. Open it with draw.io /
diagrams.net.

This index describes every declared production type and every class in the
test/example sources. Source-level Javadocs provide the corresponding class
documentation in place.

## Application

| Type | Role |
|---|---|
| `fluentquery.v1.Main` | Minimal application launch smoke check. |

## Annotations and annotation metadata

| Type | Role |
|---|---|
| `annotations.Table` | Maps an entity class to a table name and schema metadata. |
| `annotations.Column` | Maps an entity field to a column and records nullability/uniqueness metadata. |
| `annotations.JoinColumn` | Declares local and referenced column names for a relationship. |
| `annotations.cardinality.FetchType` | Declares the requested relationship fetch policy. |
| `annotations.cardinality.ManyToMany` | Relationship annotation placeholder for many-to-many fields. |
| `annotations.cardinality.ManyToOne` | Relationship annotation placeholder for many-to-one fields. |
| `annotations.cardinality.OneToMany` | Relationship annotation placeholder for one-to-many fields. |
| `annotations.cardinality.OneToOne` | Relationship annotation placeholder for one-to-one fields. |
| `annotations.scanner.AbstractAnnotationScanner` | Generic per-class cache and scanner contract for runtime annotation metadata. |
| `annotations.scanner.ColumnScanner` | Extracts `@Column` values from reflected fields. |
| `annotations.scanner.JoinColumnScanner` | Extracts relationship join-column metadata from fields. |
| `annotations.scanner.TableScanner` | Extracts `@Table` values from entity classes. |
| `annotations.scanner.data.AnnotationMetadata` | Marker type and absence sentinel for scanned annotation data. |
| `annotations.scanner.data.ColumnMetadata` | Immutable column annotation values. |
| `annotations.scanner.data.JoinColumnMetadata` | Immutable relationship key-column values. |
| `annotations.scanner.data.TableMetadata` | Immutable table name and schema values. |

Relationship annotations and schema metadata are not currently consumed by
query generation.

## Query builders and query clauses

| Type | Role |
|---|---|
| `builder.SelectQueryBuilder` | Entry point for constructing a SELECT model; `join(type, table, callback)` builds callback-based ON expressions. |
| `builder.SelectQueryBuilder.Builder` | Accumulates projection, source, join, condition, and pagination clauses. |
| `builder.ExpressionBuilder` | Builds logical and negated expression trees. |
| `builder.ConditionBuilder` | Adds value/column comparisons, parameterized BETWEEN, and IN/NOT IN predicates over values or SELECTs. |
| `clause.Query` | Marker interface for top-level query clauses. |
| `clause.Select` | Immutable model of a SELECT statement. |
| `clause.Insert` | Empty placeholder; TODO lists the target table, columns, values, builder, reader, and executor still needed for INSERT. |

## Query clauses and operators

| Type | Role |
|---|---|
| `clause.Clause` | Marker for query syntax elements. |
| `clause.Aliasable` | Marker for clauses referring to a table alias. |
| `clause.ColumnRef` | Selects mapped Java fields under a table alias. |
| `clause.TableRef` | References an entity-backed table and alias. |
| `clause.Join` | Data-only record holding a joined table, join type, and ON expression. |
| `clause.JoinType` | Enumerates supported SQL join forms. |
| `clause.Limit` | Immutable row limit. |
| `clause.Offset` | Immutable row offset. |
| `clause.Expression` | Sealed expression-tree contract. |
| `clause.Expression.ColValComparison` | Compares a mapped column to a bound value using comparison or text operators only. |
| `clause.Expression.ColumnComparison` | Compares two mapped columns; accepts comparison operators only. |
| `clause.Expression.Between` | Checks a mapped column against two independently bound inclusive range endpoints. |
| `clause.Expression.InValues` | Tests a column against a non-empty, immutable snapshot of bound values. |
| `clause.Expression.InSubquery` | Tests a column against a recursively rendered, single-column SELECT. |
| `clause.Expression.LogicalExpression` | Combines expressions using AND/OR. |
| `clause.Expression.NotExpression` | Negates an expression. |
| `clause.operators.SqlOperator` | Database-neutral sealed operator marker. |
| `clause.operators.ComparisonOperator` | Equality and ordering operators. |
| `clause.operators.LogicalOperator` | AND/OR operators. |
| `clause.operators.TextOperator` | LIKE-family operators; ILIKE and SIMILAR_TO are PostgreSQL-specific. |
| `clause.operators.PredicateOperator` | Reserved EXISTS, NOT EXISTS, and IS NULL operators; IN/NOT IN and BETWEEN have dedicated expression nodes. |

## SQL readers and parameter binding

| Type | Role |
|---|---|
| `reader.ClauseReader` | Generic clause-to-SQL reader contract. |
| `reader.ClauseWithExpression` | Labels an expression as belonging to WHERE or ON. |
| `reader.ColumnReader` | Resolves Java fields to quoted SQL column references. |
| `reader.TableReader` | Resolves and quotes table references and aliases. |
| `reader.ExpressionReader` | Renders expression trees, recursively rendering nested SELECTs and collecting ordered values. |
| `reader.JoinReader` | Renders joins and carries ON-expression and nested SELECT parameters. |
| `reader.SqlFragment` | Immutable SQL and ordered parameter values; validates inputs and prepares/binds a JDBC statement. |
| `reader.SqlIdentifier` | Quotes a single PostgreSQL identifier. |
| `reader.QueryReader` | Query-level contract returning a `SqlFragment`, SQL text, or prepared statement. |
| `reader.SelectQueryReader` | Recursively renders SELECT models, joins, predicates, and pagination, validating aliases, mapped entity types, and single-column IN subqueries. |
| `execution.JdbcSelectExecutor` | Executes a SELECT and maps result rows to typed entities or an optional first entity, including explicitly projected to-one relationships. |
| `execution.mapping.EntityRowMapper` | Instantiates entities with a no-argument constructor and maps selected scalar columns and explicitly projected to-one relationships. |

## Reflection and utility types

| Type | Role |
|---|---|
| `reader.reflect.FieldResolver` | Resolves entity fields and field/column caches. |
| `reader.reflect.TypeResolver` | Resolves entity classes to table names. |
| `reader.reflect.cache.EntityFieldCache` | Caches reflected fields and their mapped column names. |
| `reader.reflect.cache.TypeNameCache` | Caches normalized table names by entity class. |
| `utils.ListUtils` | Creates immutable list snapshots. |
| `utils.TextUtils` | Converts Java identifiers to snake case. |

## Exceptions

| Type | Role |
|---|---|
| `exception.QueryException` | Reports invalid query structure or unresolved metadata. |

## Test and example classes

| Type | Role |
|---|---|
| `Program` | Manual console example that prints a rendered SELECT statement. |
| `testing.Person` | Annotated example entity used by tests and the console sample. |
| `testing.Department` | Annotated example entity matching the departments table. |
| `testing.DbConn` | Optional `.env`-based JDBC connection helper for integration work. |
| `testing.repository.PersonRepository` | Example repository that builds parameterized person lookup queries. |
| `testing.repository.PersonRepositoryTest` | Repository-level unit tests for lookup SQL and parameters. |
| `testing.repository.Person2Repository` | Parameterized person lookup with a left join and explicit department projection; maps the joined result. |
| `testing.repository.Person2RepositoryTest` | Offline repository mapping test plus a configured-database integration test. |
| `fluentquery.v1.reader.SelectQueryReaderTest` | Unit tests for SQL generation and parameter binding. |
| `fluentquery.v1.reader.SqlFragmentTest` | Tests SQL/parameter validation, immutable snapshots, statement binding, and JDBC failure cleanup. |
| `fluentquery.v1.clause.ExpressionOperatorValidationTest` | Tests rejected operator families at expression construction. |
| `fluentquery.v1.execution.JdbcSelectExecutorTest` | Unit tests for JDBC query execution, row mapping, and resource closure. |
| `fluentquery.v1.execution.mapping.EntityRowMapperTest` | Unit tests for scalar field mapping and untouched relationship/unselected fields. |
| `fluentquery.v1.annotations.scanner.JoinColumnScannerTest` | Unit tests for relationship join-column metadata and LAZY defaults. |
| `fluentquery.v1.annotations.scanner.TableScannerTest` | Unit tests for table annotation metadata extraction. |
| `SelectQueryReaderTest.OtherEntity` | Secondary mapped fixture used to test alias/entity consistency. |
| `EntityRowMapperTest.PrivateEntity` | Fixture with private no-argument construction and primitive scalar mapping. |
| `EntityRowMapperTest.RelationshipEntity` | Fixture proving relationship fields are excluded from scalar hydration. |
| `EntityRowMapperTest.RelatedEntity` | Related entity fixture for `EntityRowMapperTest.RelationshipEntity`. |
| `JoinColumnScannerTest.RelationshipEntity` | Fixture declaring a many-to-one relationship and join-column metadata. |
| `JoinColumnScannerTest.RelatedEntity` | Related table fixture for join-column metadata scanning. |
| `TableScannerTest.NamespacedEntity` | Fixture for table name and schema metadata extraction. |
