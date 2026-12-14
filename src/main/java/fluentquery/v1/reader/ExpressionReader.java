package fluentquery.v1.reader;

import fluentquery.v1.clause.Expression;
import fluentquery.v1.clause.operators.*;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ExpressionReader implements ClauseReader<Expression> {

    private final ColumnReader columnReader;

    private String appropriateLogicalOperator(LogicalOperator operator) {
        return switch (operator) {
            case OR  -> " or ";
            case AND -> " and ";
        };
    }

    private String appropriateTextOperator(TextOperator operator) {
        return switch (operator) {
            case LIKE       -> " like ";
            case ILIKE      -> " ilike ";
            case SIMILAR_TO -> " similar to ";
        };
    }

    private String appropriateComparisonOperator(ComparisonOperator operator) {
        return switch (operator) {
            case EQUALS                 -> " = ";
            case NOT_EQUALS             -> " != ";
            case GREATER_THAN           -> " > ";
            case LESS_THAN              -> " < ";
            case GREATER_THAN_OR_EQUALS -> " >= ";
            case LESS_THAN_OR_EQUALS    -> " <= ";
        };
    }

    private String appropriatePredicateOperator(PredicateOperator operator) {
        return  switch (operator) {
            case BETWEEN    -> " between ";
            case IN         -> " in ";
            case EXISTS     -> " exists ";
            case NOT_EXISTS -> " not exists";
            case IS_NULL    -> " is null ";
            case NOT_IN     -> " not in ";
        };
    }

    private String appropriateOperator(PostgresSqlBooleanOperator operator) {
        return switch (operator) {
            case LogicalOperator    oper -> appropriateLogicalOperator(oper);
            case TextOperator       oper -> appropriateTextOperator(oper);
            case ComparisonOperator oper -> appropriateComparisonOperator(oper);
            case PredicateOperator  oper -> appropriatePredicateOperator(oper);
        };
    }

    @Override
    public String read(Expression clause) {
        StringBuilder sb = new StringBuilder();


        return sb.toString();

    }
}
