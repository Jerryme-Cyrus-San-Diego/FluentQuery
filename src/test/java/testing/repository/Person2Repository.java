package testing.repository;

import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.clause.JoinType;
import fluentquery.v1.models.Select;
import fluentquery.v1.reader.central.JdbcSelectExecutor;
import fluentquery.v1.reader.central.SelectQueryReader;
import fluentquery.v1.reader.mapping.EntityRowMapper;
import lombok.RequiredArgsConstructor;
import testing.Department;
import testing.Person;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static fluentquery.v1.clause.Column.column;
import static fluentquery.v1.clause.Join.join;
import static fluentquery.v1.clause.Table.table;
import static testing.DbConn.conn;

/** Repository that executes a person lookup using the configured SELECT reader. */
@RequiredArgsConstructor
public class Person2Repository {

    private final SelectQueryReader selectQueryReader;

    /** Returns the person with the given ID, or empty when no matching row exists. */
    public Optional<Person> getPersonById(Long id) {
        Objects.requireNonNull(id, "Person ID cannot be null");
        try (var connection = conn()) {
            return getPersonById(connection, id);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query person with ID " + id, exception);
        }
    }

    Optional<Person> getPersonById(Connection connection, Long id) throws SQLException {
        Objects.requireNonNull(connection, "Connection cannot be null");
        Objects.requireNonNull(id, "Person ID cannot be null");
        Select select = queryById(id);
        JdbcSelectExecutor executor = new JdbcSelectExecutor(selectQueryReader, new EntityRowMapper());
        return executor.findFirst(connection, select, Person.class);
    }

    Select queryById(Long id) {
        return SelectQueryBuilder.builder()
                .select(
                        column(Person.class, "p", List.of("id", "name", "age", "departmentId")),
                        column(Department.class, "d", List.of("id", "name", "address"))
                )
                .from(table(Person.class, "p"))
                .joins(
                        join(JoinType.LEFT_JOIN, table(Department.class, "d"),
                                where -> where.where(
                                        column(Person.class, "p", List.of("departmentId")))
                                        .equalToColumn(column(Department.class, "d", List.of("id"))))
                )
                .where(where -> where.where(column(Person.class, "p", List.of("id"))).equalTo(id))
                .build();
    }
}
