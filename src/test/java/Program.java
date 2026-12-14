import fluentquery.v1.clause.Column;
import fluentquery.v1.reader.ColumnReader;
import fluentquery.v1.reader.reflect.FieldResolver;
import testing.Person;


public class Program {

    public static void main(String[] args) {

        ColumnReader columnReader = new ColumnReader(new FieldResolver());

        System.out.println(columnReader.read(Column.column("name", Person.class)));
    }
}
