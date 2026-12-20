package fluentquery.v1.models;

import fluentquery.v1.clause.*;

import java.util.List;

import static fluentquery.v1.utils.ListUtils.toUnmodifiableList;

/** Immutable SELECT query model consumed by {@code SelectQueryReader}. */
public record Select(
        List<Column> columns,
        Table from,
        List<Join> joins,
        Expression where,
        Limit limit,
        Offset offset,
        Select subSelect
) implements Query {

    public Select(
            List<Column> columns, Table from,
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
