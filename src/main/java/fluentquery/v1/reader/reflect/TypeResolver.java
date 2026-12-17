package fluentquery.v1.reader.reflect;

import fluentquery.v1.reader.reflect.cache.TypeNameCache;

/** Resolves entity classes to their normalized database table names. */
public class TypeResolver implements Resolver<String> {

    /** Returns the mapped table name for an annotated entity class. */
    @Override
    public String resolve(Class<?> cl) {
        return TypeNameCache.getTableName(cl);
    }
}
