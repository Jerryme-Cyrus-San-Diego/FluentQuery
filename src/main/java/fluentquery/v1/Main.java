package fluentquery.v1;

import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.models.Select;

import static fluentquery.v1.clause.Column.column;
import static fluentquery.v1.clause.Join.join;
import static fluentquery.v1.clause.Table.table;
import static fluentquery.v1.clause.JoinType.LEFT_JOIN;

public class Main {

    public static void main(String[] args) {

        //This is equivalent to PostgresSQL query:
        // SELECT jerme
        // FROM package AS ar
        // LEFT JOIN package AS ar
        // ON jerme = 'jerme'
        // WHERE jerme = 'jerme'
        // LIMIT 3
        // OFFSET 10;
        // -- Of course this looks like a cursed query
        Select select = SelectQueryBuilder
                .builder()
                .select(column("name", "p", Package.class))
                .from(table(Package.class, "p"))
                .build();





        System.out.println(select);

    }
}