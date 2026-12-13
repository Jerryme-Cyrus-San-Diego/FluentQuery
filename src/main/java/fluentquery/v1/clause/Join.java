package fluentquery.v1.clause;

import fluentquery.v1.builder.ExpressionBuilder;

import java.util.function.Consumer;

import static java.util.Objects.requireNonNull;

public record Join(JoinType type, Table table, Expression on) implements Clause {

    private static ExpressionBuilder accept(Consumer<ExpressionBuilder> builder) {
        requireNonNull(builder);
        ExpressionBuilder expBuilder = new ExpressionBuilder();
        builder.accept(expBuilder);
        return expBuilder;
    }

    public Join(JoinType type, Table table, Consumer<ExpressionBuilder> builder) {
        this(requireNonNull(type), requireNonNull(table), accept(builder).build());
    }

    public static Join join(JoinType type, Table table, Consumer<ExpressionBuilder> builder) {
        return new Join(type, table, builder);
    }

}
