package testing.repository;

import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.clause.JoinType;
import fluentquery.v1.clause.Select;
import fluentquery.v1.execution.JdbcSelectExecutor;
import fluentquery.v1.execution.mapping.EntityRowMapper;
import fluentquery.v1.reader.SelectQueryReader;
import lombok.RequiredArgsConstructor;
import testing.Department;
import testing.Person;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static fluentquery.v1.clause.ColumnRef.of;
import static fluentquery.v1.clause.TableRef.of;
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

    /** Returns people whose joined department has one of the supplied names. */
    public List<Person> getPeopleByDepartmentNames(List<String> departmentNames) {
        Objects.requireNonNull(departmentNames, "Department names cannot be null");
        try (var connection = conn()) {
            return getPeopleByDepartmentNames(connection, departmentNames);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query people by department names", exception);
        }
    }

    List<Person> getPeopleByDepartmentNames(Connection connection, List<String> departmentNames)
            throws SQLException {
        Objects.requireNonNull(connection, "Connection cannot be null");
        Objects.requireNonNull(departmentNames, "Department names cannot be null");
        JdbcSelectExecutor executor = new JdbcSelectExecutor(selectQueryReader, new EntityRowMapper());
        return executor.query(connection, queryByDepartmentNames(departmentNames), Person.class);
    }

    /** Returns people using a department-ID subquery filtered by department name. */
    public List<Person> getPeopleByDepartmentNamesWithSubquery(List<String> departmentNames) {
        Objects.requireNonNull(departmentNames, "Department names cannot be null");
        try (var connection = conn()) {
            return getPeopleByDepartmentNamesWithSubquery(connection, departmentNames);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query people by department-name subquery", exception);
        }
    }

    List<Person> getPeopleByDepartmentNamesWithSubquery(
            Connection connection,
            List<String> departmentNames
    ) throws SQLException {
        Objects.requireNonNull(connection, "Connection cannot be null");
        Objects.requireNonNull(departmentNames, "Department names cannot be null");
        JdbcSelectExecutor executor = new JdbcSelectExecutor(selectQueryReader, new EntityRowMapper());
        return executor.query(connection, queryByDepartmentNamesWithSubquery(departmentNames), Person.class);
    }

    Select queryByDepartmentNames(List<String> departmentNames) {
        return SelectQueryBuilder.builder()
                .select(
                        of(Person.class, "p", List.of("id", "name", "age", "departmentId")),
                        of(Department.class, "d", List.of("id", "name", "address"))
                )
                .from(of(Person.class, "p"))
                .joins(
                        SelectQueryBuilder.join(JoinType.LEFT_JOIN, of(Department.class, "d"),
                                where -> where.where(
                                        of(Person.class, "p", List.of("departmentId")))
                                        .equalToColumn(of(Department.class, "d", List.of("id"))))
                )
                .where(where -> where.where(of(Department.class, "d", List.of("name")))
                        .in(departmentNames))
                .build();
    }

    Select queryByDepartmentNamesWithSubquery(List<String> departmentNames) {
        Select departments = SelectQueryBuilder.builder()
                .select(of(Department.class, "eligible", List.of("id")))
                .from(of(Department.class, "eligible"))
                .where(where -> where.where(of(Department.class, "eligible", List.of("name")))
                        .in(departmentNames))
                .build();

        return SelectQueryBuilder.builder()
                .select(
                        of(Person.class, "p", List.of("id", "name", "age", "departmentId")),
                        of(Department.class, "d", List.of("id", "name", "address"))
                )
                .from(of(Person.class, "p"))
                .joins(
                        SelectQueryBuilder.join(JoinType.LEFT_JOIN, of(Department.class, "d"),
                                where -> where.where(
                                        of(Person.class, "p", List.of("departmentId")))
                                        .equalToColumn(of(Department.class, "d", List.of("id"))))
                )
                .where(where -> where.where(of(Person.class, "p", List.of("departmentId")))
                        .in(departments))
                .build();
    }

    Select queryById(Long id) {
        return SelectQueryBuilder.builder()
                .select(
                        of(Person.class, "p", List.of("id", "name", "age", "departmentId")),
                        of(Department.class, "d", List.of("id", "name", "address"))
                )
                .from(of(Person.class, "p"))
                .joins(
                        SelectQueryBuilder.join(JoinType.LEFT_JOIN, of(Department.class, "d"),
                                where -> where.where(
                                        of(Person.class, "p", List.of("departmentId")))
                                        .equalToColumn(of(Department.class, "d", List.of("id"))))
                )
                .where(where -> where.where(of(Person.class, "p", List.of("id"))).equalTo(id))
                .build();
    }
}
