package fluentquery.v1.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Declares the local and referenced columns for an entity relationship. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface JoinColumn {

    /** Column on the declaring entity that stores the relationship key. */
    String name();

    /** Column on the related entity referenced by {@link #name()}. */
    String referencedColumnName();
}
