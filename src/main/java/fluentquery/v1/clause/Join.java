package fluentquery.v1.clause;

import fluentquery.v1.builder.ExpressionBuilder;

import java.util.function.Consumer;

import static java.util.Objects.requireNonNull;

/** Immutable table join and its optional ON expression. */
public record Join(JoinType type, TableRef table, Expression on) implements Clause {

    /** Creates a join by building its ON expression with the fluent expression builder. */
    private static ExpressionBuilder accept(Consumer<ExpressionBuilder> builder) {
        requireNonNull(builder);
        ExpressionBuilder expBuilder = new ExpressionBuilder();
        builder.accept(expBuilder);
        return expBuilder;
    }

    /** Creates a join using an expression-building callback. */
    public Join(JoinType type, TableRef table, Consumer<ExpressionBuilder> builder) {
        this(requireNonNull(type), requireNonNull(table), accept(builder).build());
    }

    /** Factory equivalent of the callback-based constructor. */
    public static Join join(JoinType type, TableRef table, Consumer<ExpressionBuilder> builder) {
        return new Join(type, table, builder);
    }

}
