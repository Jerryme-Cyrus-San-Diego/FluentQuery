package fluentquery.v1.reader.reflect;

import fluentquery.v1.reader.reflect.cache.EntityFieldCache;
import lombok.RequiredArgsConstructor;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

/** Resolves entity fields and delegates their cached metadata to {@link EntityFieldCache}. */
@RequiredArgsConstructor
public class FieldResolver implements Resolver<List<Field>> {

    /** Returns non-static entity fields with their mapped column names. */
    @Override
    public List<Field> resolve(Class<?> cl) {
        return EntityFieldCache.getFields(cl);
    }

    /** Returns the cached SQL-column-name to reflected-field mapping. */
    public Map<String, Field> getValue(Class<?> cl) {
        return EntityFieldCache.getCachedValue(cl);
    }

    /** Populates the cached Java-field-name mapping. */
    public void addToTheCache(Class<?> cl) {
        EntityFieldCache.add(cl);
    }

    /** Returns Java field names normalized to snake case. */
    public Map<String, Field> getFieldCache(Class<?> cl) {
        return EntityFieldCache.add(cl);
    }

    /** Returns an immutable snapshot of the Java-field-name cache. */
    public Map<Class<?>, Map<String, Field>> getFieldNameCache() {
        return EntityFieldCache.getFieldNameCache();
    }

}
