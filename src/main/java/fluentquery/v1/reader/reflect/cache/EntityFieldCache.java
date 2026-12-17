package fluentquery.v1.reader.reflect.cache;

import fluentquery.v1.annotations.scanner.ColumnScanner;
import fluentquery.v1.annotations.scanner.data.ColumnMetadata;
import fluentquery.v1.annotations.cardinality.ManyToMany;
import fluentquery.v1.annotations.cardinality.ManyToOne;
import fluentquery.v1.annotations.cardinality.OneToMany;
import fluentquery.v1.annotations.cardinality.OneToOne;
import fluentquery.v1.annotations.JoinColumn;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static fluentquery.v1.utils.TextUtils.*;

/** Caches reflected entity fields, mapped column names, and Java field names. */
public class EntityFieldCache {

    private static final Map<Class<?>, Map<String, Field>> FIELD_NAME_CACHE = new ConcurrentHashMap<>();

    private static final ClassValue<Map<String, Field>> FIELD_CACHE = new ClassValue<>() {
        @Override
        protected Map<String, Field> computeValue(Class<?> type) {
            Map<String, Field> columnToField = new LinkedHashMap<>();

            for (Field field : type.getDeclaredFields()) {
                if (isExcludedField(field)) {
                    continue;
                }

                String columnName = resolveColumnName(field);
                columnToField.put(columnName, field);
            }

            return Collections.unmodifiableMap(columnToField);
        }
    };

    private EntityFieldCache() {}

    /** Returns the mapped-column-name to field cache for an entity class. */
    public static Map<String, Field> getCachedValue(Class<?> cl) {
        return FIELD_CACHE.get(cl);
    }

    /** Returns all mapped entity fields in declaration order. */
    public static List<Field> getFields(Class<?> cl) {
        return FIELD_CACHE
                .get(cl)
                .values()
                .stream()
                .toList();
    }

    /** Builds and caches a Java-field-name to field map for an entity class. */
    public static Map<String, Field> add(Class<?> cl) {
        return FIELD_NAME_CACHE.computeIfAbsent(cl, type -> {
            var map = new LinkedHashMap<String, Field>();
            for (Field field : type.getDeclaredFields()) {
                if (isExcludedField(field)) {
                    continue;
                }
                map.put(camelCaseToSnakeCase(field.getName()), field);
            }
            return Collections.unmodifiableMap(map);
        });
    }

    /** Returns an immutable snapshot of cached Java-field-name mappings. */
    public static Map<Class<?>, Map<String, Field>> getFieldNameCache() {
        return Map.copyOf(FIELD_NAME_CACHE);
    }

    private static String resolveFieldName(Field field) {
        return camelCaseToSnakeCase(field.getName());
    }

    private static boolean isExcludedField(Field field) {
        return Modifier.isStatic(field.getModifiers())
                || field.isSynthetic()
                || field.isAnnotationPresent(OneToOne.class)
                || field.isAnnotationPresent(OneToMany.class)
                || field.isAnnotationPresent(ManyToOne.class)
                || field.isAnnotationPresent(ManyToMany.class)
                || field.isAnnotationPresent(JoinColumn.class);
    }

    private static String resolveColumnName(Field field) {
        ColumnMetadata metadata = ColumnScanner.INSTANCE.provideMetadata(field);

        boolean hasMetadata = metadata != null && !metadata.name().isBlank();

        if (!hasMetadata) {
            return camelCaseToSnakeCase(field.getName());
        }

        return camelCaseToSnakeCase(metadata.name());
    }

}
