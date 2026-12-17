package fluentquery.v1.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Maps an entity field to a database column and carries basic column metadata. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@Documented
public @interface Column {

    /** Explicit column name; blank names fall back to the field name in snake case. */
    String name() default "";

    /** Declares whether the mapped column is unique. */
    boolean unique() default false;

    /** Declares whether the mapped column accepts null values. */
    boolean nullable() default true;

}
