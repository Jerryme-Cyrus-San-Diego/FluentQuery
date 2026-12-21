package fluentquery.v1.reader;

import fluentquery.v1.clause.Join;
import fluentquery.v1.clause.JoinType;
import fluentquery.v1.clause.Select;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;

import static java.util.Objects.requireNonNull;

/** Renders joins and carries parameters from their ON expressions. */
@RequiredArgsConstructor
public class JoinReader implements ClauseReader<Join> {

    private final TableReader tableReader;
    private final ExpressionReader expressionReader;

    /** Renders the join SQL; use {@link #readParameterized(Join)} when binding values. */
    @Override
    public String read(Join clause) {
        return readParameterized(clause).sql();
    }

    /** Renders a join and returns ON-expression values in SQL order. */
    public SqlFragment readParameterized(Join clause) {
        return readParameterized(clause, query -> {
            throw new IllegalStateException("Rendering an IN subquery requires a SELECT query reader");
        });
    }

    /** Renders a join, recursively rendering any nested SELECT in its ON expression. */
    public SqlFragment readParameterized(Join clause, Function<Select, SqlFragment> subqueryRenderer) {
        requireNonNull(clause, "Join cannot be null");
        requireNonNull(subqueryRenderer, "Subquery renderer cannot be null");
        requireNonNull(clause.type(), "Join type cannot be null");
        requireNonNull(clause.table(), "Joined table cannot be null");
        StringBuilder join = new StringBuilder();
        List<Object> parameters = new ArrayList<>();

        join.append(appropriateJoin(clause.type()));
        join.append(tableReader.read(clause.table()));

        boolean on = (clause.type() == JoinType.CROSS_JOIN || clause.type() == JoinType.NATURAL_JOIN);

        if (on && clause.on() != null) {
            throw new IllegalArgumentException(clause.type() + " does not accept an ON expression");
        }
        if (!on && clause.on() == null) {
            throw new IllegalArgumentException(clause.type() + " requires an ON expression");
        }
        if (!on) {
            SqlFragment expression = expressionReader.readParameterized(clause.on(), subqueryRenderer);
            join.append(" on ").append(expression.sql());
            parameters.addAll(expression.parameters());
        }

        return new SqlFragment(join.toString(), parameters);
    }

    private String appropriateJoin(JoinType type) {
        return switch (type) {
            case LEFT_JOIN    -> " left join ";
            case RIGHT_JOIN   -> " right join ";
            case NATURAL_JOIN -> " natural join ";
            case NORMAL_JOIN  -> " join ";
            case INNER_JOIN   -> " inner join ";
            case OUTER_JOIN   -> " full outer join ";
            case CROSS_JOIN   -> " cross join ";
        };
    }

}
