package fluentquery.v1.builder;

import fluentquery.v1.clause.*;
import fluentquery.v1.clause.JoinType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static java.util.Objects.requireNonNull;

/**
 * Entry point and fluent builder for immutable PostgreSQL SELECT query models.
 */
@SuppressWarnings({"unused", "FieldCanBeLocal"})
public final class SelectQueryBuilder {

    private final Select select;

    private SelectQueryBuilder(Builder builder) {
        this.select = builder.build();
    }

    /** Creates a new builder for a SELECT query. */
    public static Builder builder() {
        return new Builder();
    }

    /** Creates a join by building its ON expression with the fluent expression builder. */
    public static Join join(JoinType type, TableRef table, Consumer<ExpressionBuilder> builder) {
        requireNonNull(type);
        requireNonNull(table);
        requireNonNull(builder);
        ExpressionBuilder expressionBuilder = new ExpressionBuilder();
        builder.accept(expressionBuilder);
        return new Join(type, table, expressionBuilder.build());
    }

    /** Accumulates projection, source, join, condition, and pagination clauses. */
    public static class Builder {

        private List<ColumnRef> columns;
        private TableRef from;
        private List<Join> joins;
        private Expression where;
        private Limit limit;
        private Offset offset;
        private Select subSelect;

        private Builder() {}

        private void validateJoins(Join[] joins) {
            Arrays
                .stream(joins)
                .forEach(join -> {
                    if (join == null) {
                        throw new IllegalArgumentException("Null type operator");
                    }

                    var type = join.type();

                    if (type == null) {
                        throw new IllegalArgumentException("Null join type");
                    }

                    boolean onClauseLess = type == JoinType.NATURAL_JOIN || type == JoinType.CROSS_JOIN;

                    if (onClauseLess && join.on() != null) {
                        throw new IllegalArgumentException("On clause with " + type.name() + " join");
                    }

                    if (!onClauseLess && join.on() == null) {
                        throw new IllegalArgumentException("Null on clause with selected join type");
                    }
                });
        }

        public Builder select(ColumnRef... columns) {
            this.columns = new ArrayList<>();
            requireNonNull(columns);
            Arrays
                    .stream(columns)
                    .forEach(column -> {
                        if (column == null) {
                            throw new IllegalArgumentException("Null column is selected");
                        }
                    });

            this.columns.addAll(Arrays.asList(columns));

            return this;
        }

        public Builder joins(Join... joins) {
            this.joins = new ArrayList<>();

            requireNonNull(joins);
            validateJoins(joins);

            this.joins.addAll(Arrays.asList(joins));

            return this;
        }

        public Builder from(TableRef table) {
            requireNonNull(table);

            if (from != null) {
                throw new IllegalArgumentException("Cannot have more than 1 FROM clause in a single query. \n" +
                        "2nd reference to select from: " + table.classReference().getSimpleName());
            }

            this.from = table;
            return this;
        }

        public Builder where(Expression expression) {
            requireNonNull(expression);
            this.where = expression;
            return this;
        }

        public Builder where(Consumer<ExpressionBuilder> builder) {
            ExpressionBuilder expBuilder = new ExpressionBuilder();
            builder.accept(expBuilder);
            this.where = expBuilder.build();
            return this;
        }

        public Builder offset(int offset) {
            if (offset < 0) {
                throw new IllegalArgumentException("Offset cannot be negative");
            }

            this.offset = new Offset(offset);
            return this;
        }

        public Builder limit(int limit) {
            if (limit < 0) {
                throw new IllegalArgumentException("Limit cannot be negative");
            }

            this.limit = new Limit(limit);
            return this;
        }

        public Select build() {

            requireNonNull(this.from, "No table to select from.");

            List<ColumnRef> columns = this.columns == null
                    ? new ArrayList<>()
                    : new ArrayList<>(this.columns);

            List<Join> joins     = this.joins == null
                    ? new ArrayList<>()
                    : new ArrayList<>(this.joins);

            return new Select(columns, this.from, joins, this.where, this.limit, this.offset, null);
        }
    }

}
