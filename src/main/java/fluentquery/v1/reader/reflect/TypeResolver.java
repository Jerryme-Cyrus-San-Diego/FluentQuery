package fluentquery.v1.reader.reflect;

import fluentquery.v1.reader.reflect.cache.TypeCache;

public class TypeResolver implements Resolver<String> {

    @Override
    public String resolve(Class<?> cl) {
        return TypeCache.getTableName(cl);
    }
}
