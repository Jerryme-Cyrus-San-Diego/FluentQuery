package fluentquery.v1.clause;

import java.util.List;

import static fluentquery.v1.utils.ListUtils.toUnmodifiableList;

/** Immutable SELECT query model consumed by {@code SelectQueryReader}. */
public record Select(
        List<ColumnRef> columns,
        TableRef from,
        List<Join> joins,
        Expression where,
        Limit limit,
        Offset offset,
        Select subSelect
) implements Query {

    public Select(
            List<ColumnRef> columns, TableRef from,
            List<Join> joins, Expression where,
            Limit limit, Offset offset,
            Select subSelect) {
        this.columns = toUnmodifiableList(columns);
        this.from = from;
        this.joins = toUnmodifiableList(joins);
        this.where = where;
        this.limit = limit;
        this.offset = offset;
        this.subSelect = subSelect;
    }
}
