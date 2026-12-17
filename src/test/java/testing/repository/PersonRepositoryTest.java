package testing.repository;

import fluentquery.v1.reader.ColumnReader;
import fluentquery.v1.reader.ExpressionReader;
import fluentquery.v1.reader.JoinReader;
import fluentquery.v1.reader.TableReader;
import fluentquery.v1.reader.central.ParameterizedQuery;
import fluentquery.v1.reader.central.SelectQueryReader;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.reader.reflect.TypeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Demonstrates and verifies repository-style query construction. */
class PersonRepositoryTest {

    private PersonRepository repository;

    @BeforeEach
    void setUp() {
        TableReader tableReader = new TableReader(new TypeResolver());
        ColumnReader columnReader = new ColumnReader(new FieldResolver());
        ExpressionReader expressionReader = new ExpressionReader(columnReader);
        SelectQueryReader queryReader = new SelectQueryReader(
                tableReader,
                columnReader,
                new JoinReader(tableReader, expressionReader),
                expressionReader
        );
        repository = new PersonRepository(queryReader);
    }

    @Test
    void findByIdReturnsSqlAndTheIdParameter() {
        ParameterizedQuery query = repository.findById(42L);

        assertEquals(
                "select \"p\".\"id\", \"p\".\"name\", \"p\".\"age\" "
                        + "from \"people\" as \"p\" where \"p\".\"id\" = ?",
                query.sql()
        );
        assertEquals(List.of(42L), query.parameters());
    }

    @Test
    void findOlderThanReturnsSqlAndTheAgeParameter() {
        ParameterizedQuery query = repository.findOlderThan(21);

        assertEquals(
                "select \"p\".\"id\", \"p\".\"name\" "
                        + "from \"people\" as \"p\" where \"p\".\"age\" > ?",
                query.sql()
        );
        assertEquals(List.of(21), query.parameters());
    }

    @Test
    void findAllWithDepartmentsUsesTheShownSchemaAndKeepsPeopleWithoutDepartments() {
        ParameterizedQuery query = repository.findAllWithDepartments();

        assertEquals(
                "select \"p\".\"id\" as \"p__id\", \"p\".\"name\" as \"p__name\", "
                        + "\"p\".\"age\" as \"p__age\", \"p\".\"department_id\" as \"p__department_id\", "
                        + "\"d\".\"name\" as \"d__name\", \"d\".\"address\" as \"d__address\" "
                        + "from \"people\" as \"p\" "
                        + "left join \"departments\" as \"d\" "
                        + "on \"p\".\"department_id\" = \"d\".\"id\"",
                query.sql()
        );
        assertEquals(List.of(), query.parameters());
    }
}
