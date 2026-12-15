package fluentquery.v1.reader.reflect.cache;

import fluentquery.v1.annotations.scanner.ColumnScanner;
import fluentquery.v1.annotations.scanner.data.ColumnMetadata;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static fluentquery.v1.utils.TextUtils.*;

/**
 * A static class that represents the cache of fetched fields.
 */
public class EntityFieldCache {

    private static final ClassValue<Map<String, Field>> FIELD_CACHE = new ClassValue<>() {
        @Override
        protected Map<String, Field> computeValue(Class<?> type) {
            Map<String, Field> columnToField = new LinkedHashMap<>();

            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                    continue;
                }

                field.setAccessible(true);
                String columnName = resolveColumnName(field);
                columnToField.put(columnName, field);
            }

            return Collections.unmodifiableMap(columnToField);
        }
    };

    private EntityFieldCache() {}

    public static Map<String, Field> getCachedValue(Class<?> cl) {
        return FIELD_CACHE.get(cl);
    }

    public static List<Field> getFields(Class<?> cl) {
        return FIELD_CACHE
                .get(cl)
                .values()
                .stream()
                .toList();
    }

    private static String resolveColumnName(Field field) {
        ColumnMetadata metadata = ColumnScanner.INSTANCE.provideMetadata(field);

        return (metadata != null && !metadata.name().isBlank())
                ? camelCaseToSnakeCase(metadata.name())
                : camelCaseToSnakeCase(field.getName());
    }

}
