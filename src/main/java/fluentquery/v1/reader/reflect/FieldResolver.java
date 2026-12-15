package fluentquery.v1.reader.reflect;

import fluentquery.v1.reader.reflect.cache.EntityFieldCache;
import lombok.RequiredArgsConstructor;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class FieldResolver implements Resolver<List<Field>> {

    @Override
    public List<Field> resolve(Class<?> cl) {
        return EntityFieldCache.getFields(cl);
    }

    public Map<String, Field> getValue(Class<?> cl) {
        return EntityFieldCache.getCachedValue(cl);
    }
}
