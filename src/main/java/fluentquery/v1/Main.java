package fluentquery.v1;

import fluentquery.v1.builder.SelectQueryBuilder;
import fluentquery.v1.clause.Column;
import fluentquery.v1.clause.Expression;
import fluentquery.v1.models.Select;
import fluentquery.v1.reader.ClauseReader;
import fluentquery.v1.reader.ColumnReader;

import java.util.Arrays;
import java.util.Map;

import static fluentquery.v1.clause.Column.column;
import static fluentquery.v1.clause.Join.join;
import static fluentquery.v1.clause.Table.table;
import static fluentquery.v1.clause.JoinType.LEFT_JOIN;

public class Main {

    public static void rotate(int[] nums, int k) {
        int n = nums.length;
        int f = n - k, g = f, i = 0;

        while (i != f) {
            int temp  = nums[i];
            nums[i++] = nums[g];
            nums[g++] = temp;
        }
    }

    public static void main(String[] args) {

        Map<int[], Integer> map = Map.of(
                new int[] {1,2,3,4,5,6,7}, 3,
                new int[] {-1,-100,3,99}, 2
        );

        for (var s : map.entrySet()) {
            var arr = s.getKey();
            int k   = s.getValue();

            rotate(arr, k);
            System.out.println(Arrays.toString(arr));
        }

        /*Select select =
                SelectQueryBuilder
                        .builder()
                        .select(column("jerme", null))
                        .from(table(Package.class, "ar"))
                        .joins(
                                join(LEFT_JOIN, table(Package.class, "ar"),
                                        expr -> expr
                                                .where(column("jerme", null))
                                                .equalTo("jerme"))
                        )
                        .where(exp -> exp.where(column("jerme", null)).equalTo("jerme"))
                        .limit(3)
                        .offset(10)
                        .build();



        System.out.println(select);*/
    }
}