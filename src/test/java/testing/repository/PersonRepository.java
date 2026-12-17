package testing.repository;

import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.clause.Join;
import fluentquery.v1.clause.JoinType;
import fluentquery.v1.models.Select;
import fluentquery.v1.reader.central.ParameterizedQuery;
import fluentquery.v1.reader.central.SelectQueryReader;
import testing.Department;
import testing.Person;

import java.util.List;

import static fluentquery.v1.clause.Column.column;
import static fluentquery.v1.clause.Table.table;

/** Example repository that creates parameterized SELECT queries for people. */
public class PersonRepository {

    private final SelectQueryReader queryReader;

    /** Creates the repository with the application's configured SELECT reader. */
    public PersonRepository(SelectQueryReader queryReader) {
        this.queryReader = queryReader;
    }

    /** Builds a parameterized lookup by person ID. */
    public ParameterizedQuery findById(long id) {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id", "name", "age")))
                .from(table(Person.class, "p"))
                .where(where -> where.where(column(Person.class, "p", List.of("id"))).equalTo(id))
                .build();
        return queryReader.toParameterizedQuery(query);
    }

    /** Builds a parameterized lookup for people above a minimum age. */
    public ParameterizedQuery findOlderThan(int minimumAge) {
        Select query = SelectQueryBuilder.builder()
                .select(column(Person.class, "p", List.of("id", "name")))
                .from(table(Person.class, "p"))
                .where(where -> where.where(column(Person.class, "p", List.of("age"))).greaterThan(minimumAge))
                .build();
        return queryReader.toParameterizedQuery(query);
    }

    /** Builds a left-joined people/department query, retaining people without a department. */
    public ParameterizedQuery findAllWithDepartments() {
        Select query = SelectQueryBuilder.builder()
                .select(
                        column(Person.class, "p", List.of("id", "name", "age", "departmentId")),
                        column(Department.class, "d", List.of("name", "address"))
                )
                .from(table(Person.class, "p"))
                .joins(Join.join(
                        JoinType.LEFT_JOIN,
                        table(Department.class, "d"),
                        on -> on.where(column(Person.class, "p", List.of("departmentId")))
                                .equalToColumn(column(Department.class, "d", List.of("id")))
                ))
                .build();
        return queryReader.toParameterizedQuery(query);
    }
}
