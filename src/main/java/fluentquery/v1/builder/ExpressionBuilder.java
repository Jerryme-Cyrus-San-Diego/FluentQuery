package fluentquery.v1.builder;

import fluentquery.v1.clause.ColumnRef;
import fluentquery.v1.clause.Expression;
import fluentquery.v1.clause.operators.LogicalOperator;

import java.util.function.Consumer;

import static java.util.Objects.requireNonNull;

/** Builds comparison, logical, and negated expression trees. */
public class ExpressionBuilder {

    private Expression expression;

    public ConditionBuilder where(ColumnRef column) {
        return new ConditionBuilder(this, column, null);
    }

    public void append(Expression next, LogicalOperator oper) {
        if (expression == null) {
            expression = next;
            return;
        }

        expression = new Expression.LogicalExpression(expression, oper, next);
    }

    public ConditionBuilder and(ColumnRef column) {
        requireNonNull(column);
        return new ConditionBuilder(this, column, LogicalOperator.AND);
    }

    public ConditionBuilder or(ColumnRef column) {
        requireNonNull(column);
        return new ConditionBuilder(this, column, LogicalOperator.OR);
    }

    public ExpressionBuilder not(Consumer<ExpressionBuilder> con) {
        requireNonNull(con);
        ExpressionBuilder inner = new ExpressionBuilder();

        con.accept(inner);

        Expression innerInner = inner.build();

        expression = new Expression.NotExpression(innerInner);

        return this;
    }

    public Expression build() {
        if (this.expression == null) {
            throw new IllegalStateException("No expression has been built yet.");
        }

        return expression;
    }
}
