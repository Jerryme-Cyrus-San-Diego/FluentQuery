package fluentquery.v1.reader.reflect;

import fluentquery.v1.reader.reflect.cache.TypeNameCache;

/** Resolves entity classes to their normalized database table names. */
public class TypeResolver {

    /** Returns the mapped table name for an annotated entity class. */
    public String resolve(Class<?> cl) {
        return TypeNameCache.getTableName(cl);
    }
}
