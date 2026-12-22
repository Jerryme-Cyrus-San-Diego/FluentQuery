# FluentQuery project decisions

This document records the project's established design decisions, their
rationale, and the boundaries that remain intentional or unresolved. It
consolidates the decisions available in the session handoff, project
documentation, and implementation checkpoints. The source code and tests
define the current behavior; this record explains why that behavior exists.

## Product direction and scope

- FluentQuery is a Java 21, PostgreSQL-oriented query builder with selected
  lightweight ORM capabilities. It is not intended to be described as a
  complete ORM or production-ready persistence framework.
- Prefer clear module responsibilities and incremental, tested changes over
  large architectural rewrites. The initial scalability assessment was
  positive about the one-class/one-job direction, but identified metadata
  ownership, validation, relationship behavior, and feature completeness as
  work required before production use.
- Add capabilities through the existing builder, immutable query model,
  reader, execution, and mapping flow. Reuse existing metadata and binding
  mechanisms instead of adding parallel frameworks for the same job.
- Unsupported behavior should be documented rather than implied. In
  particular, annotation metadata does not automatically mean that query
  generation or entity hydration supports that feature.

## Architecture and module boundaries

The intended flow is:

1. Builders create immutable clauses and expression trees.
2. Clause/query models represent intent without depending on builders,
   readers, or JDBC.
3. Readers validate and render models as SQL plus ordered parameter values.
4. JDBC execution prepares, binds, executes, and delegates row mapping.
5. Mapping turns result-set rows into entities.

Responsibilities are organized under `fluentquery.v1`:

| Package | Responsibility |
|---|---|
| `annotations` and `annotations.scanner` | Entity annotations and extraction of annotation metadata. |
| `builder` | Fluent construction of SELECT, INSERT, and expression models. |
| `clause` | Immutable query models, clauses, references, joins, expressions, and operators. |
| `exception` | Query construction and rendering exceptions, independent of builders/readers. |
| `reader` | SQL rendering, identifier quoting, and the JDBC-independent `SqlFragment` value. |
| `reader.reflect` | Entity field and type resolution, including reflection caches. |
| `execution` | JDBC statement preparation and query execution. |
| `execution.mapping` | Result-set-to-entity mapping. |
| `utils` | Shared naming and display helpers. |

Dependency rules:

- Builders may depend on clause models; clause models must not depend on
  builders. This specifically keeps `Join` independent from expression
  construction.
- Readers depend on clause models and metadata helpers, not on builders.
- Execution depends on query readers, clauses, JDBC, and mapping. Rendering
  must not own JDBC statement creation or execution.
- `QueryReader<T>` is the generic rendering boundary used by executors; the
  executors should not require concrete SELECT/INSERT reader implementations.
- `SqlFragment` contains immutable SQL and ordered values. JDBC concerns belong
  in `JdbcStatementPreparer` and the executors.
- `EntityRowMapper` owns row mapping; executors own statement lifecycle and
  result iteration.

Refactoring decisions that established these boundaries:

- Query models (`Query`, `Select`, and `Insert`) belong in `clause`, not a
  package named `models` that could be confused with domain entities.
- Reader types live in `reader`; JDBC executors live in `execution`; entity
  mapping lives in `execution.mapping`.
- Clause records are named `TableRef` and `ColumnRef` to distinguish them from
  the `@Table` and `@Column` annotations. Their factories are `of(...)`.
- `Join` is a data record. Callback-based ON-expression construction is
  `SelectQueryBuilder.join(type, table, callback)`.
- `QueryException` belongs in the neutral `exception` package.
- Unused resolver/cache APIs were removed after checking call sites. Existing
  cache ownership remains in the cache types; similarly named caches with
  different key purposes were not merged just because they both cache fields.
- `Offset` exposes an `offset` value/accessor, not a misleading `limit`.
- The duplicate SQL-plus-parameters representations were consolidated into
  `SqlFragment`.

These moves and renames are public API changes for callers using the old
package paths, clause type names, factories, join callback API, or exception
package. No compatibility aliases were selected.

## SQL rendering, identifiers, and values

- All user-provided data values are bound parameters, never concatenated into
  SQL. Render placeholders as `?` and preserve the exact parameter order.
  This includes comparison values, BETWEEN endpoints, IN collection members,
  nested SELECT values, JOIN ON values, and pagination values.
- SQL identifiers are resolved from entity mappings and quoted. User input
  values and identifiers are different concepts: identifiers are validated
  and quoted, while values are passed separately to JDBC.
- Parameterized SQL is a defense against value-based SQL injection; it does
  not replace authorization, access control, safe credential handling, or
  query-policy validation.
- `SqlFragment` and query parameter collections are defensively copied and
  immutable. SQL `NULL` values must be preserved for reference-valued columns;
  therefore snapshots cannot use `List.copyOf` where it would reject null
  elements.
- The reader API's `read(...)` method returns SQL text only, with no bound
  values. It is for inspection/output, not execution. Execution uses a
  `SqlFragment` and JDBC binding.
- The SQL formatter is presentation-only. `SelectQueryReader.read(...)`
  formats readable output, but `toSqlFragment(...)` remains compact and is
  what JDBC execution uses. Formatting is not SQL parsing, validation,
  normalization, or a safe substitute for parameter binding.
- `@Table.schema` is retained as metadata but is not currently rendered as a
  schema-qualified table name. Schema-qualified names were not silently
  inferred or introduced as part of other SQL work.
- The project targets PostgreSQL. `ILIKE` and `SIMILAR TO` are PostgreSQL
  specific; database execution remains the final authority on SQL validity.

## Query and expression model decisions

### Expressions and operators

- Expressions are represented as a typed tree, including comparisons,
  logical composition, negation, BETWEEN, and membership nodes. Negation is
  modeled by `NotExpression` around an expression rather than by duplicating
  every positive operator.
- Comparison, text, logical, and predicate operators are separate concerns.
  `SqlOperator` is the neutral operator marker; construction validates that
  each operator family is used only in its supported expression form.
- Logical operators are represented by logical-expression nodes. IN/NOT IN
  and BETWEEN have dedicated nodes because they carry operands beyond a bare
  operator enum.
- `EXISTS`, `NOT EXISTS`, and `IS NULL` remain reserved/unsupported predicate
  operators. They were not made to appear implemented merely by being present
  as enum values.
- Range checks use an explicit `Between` expression. Lower and upper bounds
  are separately parameterized, in that order; negation is expressed with
  `NotExpression`.
- SQL boolean precedence/parentheses are the renderer's responsibility;
  expression composition does not interpolate raw SQL fragments.

### Pagination

- `LIMIT` and `OFFSET` values are bound parameters, not interpolated.
- `LIMIT` renders with the SQL keyword `limit`; offset is separately modeled
  and exposed as `offset`.
- Supported cases include LIMIT alone, OFFSET alone, and LIMIT with OFFSET.
  Negative pagination values are rejected; zero and non-negative boundary
  values are tested.

### JOINs

- A JOIN stores join type, target table reference, and ON expression as data.
- Callback-based ON expression construction is provided by the SELECT builder
  factory, not by a builder-aware `Join` record.
- The project covers the supported join forms in rendering tests, and
  distinguishes joins requiring ON expressions from NATURAL/CROSS forms that
  do not use ON expressions.
- Relationship annotations do not automatically create joins; callers
  construct the join and projection explicitly.

## IN, NOT IN, and subqueries

The execution semantics were explicitly chosen before implementation:

- A SELECT subquery is rendered recursively inside the outer SQL, such as
  `column IN (SELECT ...)`, and PostgreSQL evaluates it.
- Do not execute the inner SELECT separately and materialize its rows in a
  Java `List` before running the outer query. The intended path is one final
  SQL statement and one JDBC execution.
- An IN subquery is represented on the expression tree, not through the
  existing, unused `Select.subSelect` field/builder property.

Public builder forms are:

- `.in(Collection<?>)` and `.notIn(Collection<?>)`
- `.in(Select)` and `.notIn(Select)`

Collection behavior:

- A null collection or an empty collection is rejected.
- Values are snapshotted and bound in order; null members are preserved to
  retain SQL's normal three-valued IN/NOT IN semantics.
- Collection values are never interpolated into SQL.

Subquery behavior:

- The subquery must project exactly one output column, counting selected
  fields across projections.
- Subquery aliases are scoped and validated within that subquery.
- Correlated subqueries are not supported; references to outer aliases are
  rejected.
- Nested subqueries are recursively rendered and may be used in WHERE and JOIN
  ON expressions.
- Low-level expression/join readers need the recursive renderer callback for
  subqueries. The normal `SelectQueryReader` pipeline supplies it.

Not selected: separate nested-query execution, Java-side materialization,
correlated subqueries, and empty-collection rewriting to a constant predicate.

## Entity mapping and relationships

### Entity construction and scalar fields

- The chosen mapping style is Hibernate-like in the limited sense that the
  mapper constructs an entity using an accessible no-argument constructor,
  then reflectively assigns selected fields.
- Private fields and private no-argument constructors may be accessed
  reflectively. This was preferred over requiring public setters or
  constructors for the current mapping design.
- Scalar field-to-column mapping uses `@Column` metadata, with the project's
  snake-case naming fallback where applicable.
- Only selected scalar fields are populated; unselected fields keep Java
  defaults. Unknown result labels are ignored, while duplicate labels mapping
  to the same field fail explicitly.
- SQL NULL is supported for reference types. Assigning SQL NULL to a
  primitive is rejected rather than silently coercing it.
- Common numeric, date/time, UUID, and enum conversions are handled by the
  mapper; unsupported conversions fail explicitly.
- A single-result API returns `Optional<T>`; list queries return `List<T>`.
  `findFirst` returns the first row rather than asserting database uniqueness.

### Relationship behavior

- `FetchType.LAZY` means the library does not implicitly fetch or populate a
  relationship. No lazy proxy, deferred loading, or automatic EAGER behavior
  was selected.
- `@JoinColumn` records the local and referenced key-column metadata through
  the scanner pattern. This metadata alone does not drive query generation.
- To hydrate a to-one relationship, the caller explicitly joins and projects
  the related entity. Alias-prefixed result labels keep columns from separate
  projections unambiguous.
- Explicit to-one hydration supports `@ManyToOne` and `@OneToOne` with
  `@JoinColumn`. A missing LEFT JOIN row produces a null relationship.
- Relationship matching is based on relationship annotations plus target
  entity type. If more than one annotated relationship on the root entity
  points to the same type and cannot be disambiguated, mapping fails.
- `@OneToMany` and `@ManyToMany` collection hydration is not implemented.
  Automatic relationship joins and a general relationship loading strategy
  are deferred.
- Relationship fields are excluded from scalar field caches, including fields
  annotated with `@JoinColumn`.
- INSERT `RETURNING *` reuses scalar entity mapping but does not hydrate
  relationship fields.

## Single-row INSERT

The user confirmed INSERT is one entity/row per statement:

- The `Insert` model carries an entity-backed `TableRef`, Java entity field
  names, matching ordered values, and a `returning` flag.
- INSERT columns are Java field names (`List<String>`), not `ColumnRef`s.
  `ColumnRef` represents aliased SELECT projections; the INSERT target entity
  provides sufficient context to resolve Java names through mapped metadata.
- Mapped SQL column names are resolved through the existing column reader and
  quoted. Unknown fields and relationship fields are rejected; duplicate
  mapped columns are rejected.
- An alias-free `TableRef.of(Class<?>)` overload is used for the target.
- Column/value list lengths must match; missing/empty lists and blank/null
  field names are rejected. Values may be null and are bound in order.
- `returning(true)` emits PostgreSQL `RETURNING *`. The returned row is mapped
  through the existing `EntityRowMapper`; selecting particular RETURNING
  columns was not added.
- Without RETURNING, execution uses `executeUpdate()` and returns an empty
  `Optional`. With RETURNING, execution uses `executeQuery()` and returns the
  mapped entity if a row exists. It rejects more than one row because the
  model represents a single-row insert.
- Batch INSERT, `DEFAULT VALUES`, upsert, schema qualification, and configurable
  RETURNING projections remain unsupported.

## Testing and documentation decisions

- Prefer focused tests at each layer: model/builder invariants, SQL rendering,
  JDBC binding/execution, mapping, and repository behavior.
- JDBC proxy tests are used to verify SQL passed to `prepareStatement`, bound
  values/order, result mapping, and resource closure without requiring a live
  database.
- Repository integration tests use local `.env` connection configuration.
  The Person INSERT integration test uses a transaction and rolls back its
  inserted row after verifying the returned entity.
- Document limitations alongside features so callers do not mistake metadata
  or placeholder types for supported runtime behavior.
- Keep `README.md` for orientation and usage, `docs/CLASS_REFERENCE.md` for
  type roles, `docs/TESTING.md` for test contracts and commands, and this file
  for the reasons and durable design decisions.
- Both draw.io files are maintained: one flow-graph page plus focused UML
  pages for query models, expressions, builder/SQL, JDBC/reflection,
  annotations, and metadata/utilities. XML and connector validation catches
  structural defects, but does not replace visual review in draw.io.
- Generated Javadocs are part of API validation. Documentation-only changes
  do not need code tests unless documentation checks exist.
- Changes are not committed unless the user asks. Preserve unrelated dirty or
  untracked worktree files.

## Deferred or unsupported decisions

These are deliberately not implied as implemented:

- Automatic joins or automatic relationship hydration based on `FetchType`.
- Lazy proxies/deferred relationship loads.
- Collection relationship hydration.
- Correlated subqueries.
- `EXISTS`, `NOT EXISTS`, or `IS NULL`.
- Batch INSERT, upsert, `DEFAULT VALUES`, selected RETURNING columns.
- Schema-qualified table rendering.
- A SQL parser/validator/normalizer behind `TextUtils.formatQuery`.

Revisit these only with an explicit behavior decision and tests for the
database and API semantics.

## Decision record maintenance

When a decision changes, update this document in the same change as the
implementation and its API/testing documentation. Mark superseded choices as
historical rather than silently deleting them. For exact current method
signatures and test coverage, use the source, [class reference](CLASS_REFERENCE.md),
[testing guide](TESTING.md), and [session handoff](SESSION_HANDOFF.md).
