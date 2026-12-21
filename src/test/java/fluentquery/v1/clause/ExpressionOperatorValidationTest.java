package fluentquery.v1.clause;

import fluentquery.v1.clause.operators.LogicalOperator;
import fluentquery.v1.clause.operators.PredicateOperator;
import org.junit.jupiter.api.Test;
import testing.Person;

import java.util.List;

import static fluentquery.v1.clause.ColumnRef.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpressionOperatorValidationTest {

    @Test
    void valueComparisonRejectsLogicalOperators() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Expression.ColValComparison(
                        of(Person.class, "p", List.of("age")),
                        LogicalOperator.AND,
                        18
                )
        );

        assertEquals("Value comparisons accept only comparison or text operators", exception.getMessage());
    }

    @Test
    void valueComparisonRejectsPredicateOperators() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Expression.ColValComparison(
                        of(Person.class, "p", List.of("age")),
                        PredicateOperator.EXISTS,
                        18
                )
        );

        assertEquals("Value comparisons accept only comparison or text operators", exception.getMessage());
    }

    @Test
    void columnComparisonRejectsLogicalOperators() {
        ColumnRef age = of(Person.class, "p", List.of("age"));
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Expression.ColumnComparison(age, LogicalOperator.AND, age)
        );

        assertEquals("Column comparisons accept only comparison operators", exception.getMessage());
    }

    @Test
    void columnComparisonRejectsPredicateOperators() {
        ColumnRef age = of(Person.class, "p", List.of("age"));
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Expression.ColumnComparison(age, PredicateOperator.EXISTS, age)
        );

        assertEquals("Column comparisons accept only comparison operators", exception.getMessage());
    }
}
