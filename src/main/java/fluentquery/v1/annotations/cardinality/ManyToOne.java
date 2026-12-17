package fluentquery.v1.annotations.cardinality;

import java.lang.annotation.ElementType;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a field as the many side of a many-to-one relationship. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@Documented
public @interface ManyToOne {

    /** Requested fetch policy; currently descriptive metadata only. */
    FetchType fetch() default FetchType.LAZY;

}
