package fluentquery.v1.reader.reflect;

import fluentquery.v1.annotations.Column;
import fluentquery.v1.annotations.scanner.data.AnnotationMetadata;
import lombok.RequiredArgsConstructor;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static fluentquery.v1.utils.TextUtils.camelCaseToSnakeCase;

@RequiredArgsConstructor
public class FieldResolver implements Resolver<List<Field>> {

    // The class (entity) to get the field from : map of the column name
    // or the generated name for non-annotated fields to the field itself
    private static final Map<Class<?>, Map<String, Field>> FIELD_CACHE = new ConcurrentHashMap<>();

    private Field setFieldToAccessible(Field field) {
        field.setAccessible(true);
        return field;
    }

    /**
     * Automatically sets the accessibility of a field to accessible
     * @param cl class
     * @return Field[]
     */
    private List<Field> getFields(Class<?> cl) {
        if (FIELD_CACHE.containsKey(cl)) {
            return FIELD_CACHE
                    .get(cl)
                    .values()
                    .stream()
                    .toList();
        }

        return Arrays
                .stream(cl.getDeclaredFields())
                .map(this::setFieldToAccessible)
                .toList();
    }

    private String resolveFieldWithName(Field field, Class<? extends Annotation> annotation) {
        if (field.isAnnotationPresent(annotation)) {
            Annotation anno = field.getAnnotation(annotation);

            if (anno instanceof Column column) {
                String name = column.name();

                if (!name.isBlank()) return camelCaseToSnakeCase(name);
            }
        }

        return camelCaseToSnakeCase(field.getName());
    }

    @Override
    public List<Field> resolve(Class<?> cl) {
        List<Field> fields = getFields(cl);

        return List.of(new Field[] {});
    }

    public static Map<Class<?>, Map<String, Field>> getFieldCache() {
        return Map.copyOf(FIELD_CACHE);
    }

}
