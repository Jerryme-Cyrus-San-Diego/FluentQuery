package fluentquery.v1.annotations;

import java.lang.annotation.*;

/** Maps an entity class to a database table. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Table {

    /** Explicit table name; blank names fall back to the class name in snake case. */
    String name() default "";

    /** Database schema name. Schema resolution is not currently applied by the SQL renderer. */
    String schema() default "";

}
