package fluentquery.v1.reader.reflect;

import fluentquery.v1.reader.reflect.cache.EntityFieldCache;
import lombok.RequiredArgsConstructor;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

/** Resolves entity fields and delegates their cached metadata to {@link EntityFieldCache}. */
@RequiredArgsConstructor
public class FieldResolver {

    /** Returns non-static entity fields with their mapped column names. */
    public List<Field> resolve(Class<?> cl) {
        return EntityFieldCache.getFields(cl);
    }

    /** Returns the cached SQL-column-name to reflected-field mapping. */
    public Map<String, Field> getValue(Class<?> cl) {
        return EntityFieldCache.getCachedValue(cl);
    }

    /** Returns Java field names normalized to snake case. */
    public Map<String, Field> getFieldCache(Class<?> cl) {
        return EntityFieldCache.add(cl);
    }

}
