import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.clause.ColumnRef;
import fluentquery.v1.clause.TableRef;
import fluentquery.v1.clause.Select;
import fluentquery.v1.reader.ColumnReader;
import fluentquery.v1.reader.ExpressionReader;
import fluentquery.v1.reader.JoinReader;
import fluentquery.v1.reader.TableReader;
import fluentquery.v1.reader.SelectQueryReader;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.reader.reflect.TypeResolver;
import testing.Person;

import java.util.List;

import static fluentquery.v1.clause.ColumnRef.of;
import static fluentquery.v1.clause.TableRef.of;

/** Manual console example for rendering a SELECT query against the Person mapping. */
public class Program {

    public static void main(String[] args) {
        TableReader reader = new TableReader(new TypeResolver());
        ColumnReader cReader = new ColumnReader(new FieldResolver());
        ExpressionReader expReader = new ExpressionReader(cReader);

        SelectQueryReader sqr = new SelectQueryReader(reader, cReader, new JoinReader(reader, expReader), expReader);

        Select select = SelectQueryBuilder
                .builder()
                .select(of(Person.class, "p", List.of("name", "id", "age", "departmentId")))
                .from(of(Person.class, "p"))
                .build();

        System.out.println(sqr.read(select));

    }
}
