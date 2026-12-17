package fluentquery.v1.clause;

/** Join variants supported by the SQL renderer. */
public enum JoinType {
    LEFT_JOIN,
    RIGHT_JOIN,
    NATURAL_JOIN,
    NORMAL_JOIN, //JOIN
    INNER_JOIN,
    OUTER_JOIN,
    CROSS_JOIN
}
