package fluentquery.v1.reader.reflect.cache;

import fluentquery.v1.annotations.scanner.TableScanner;
import fluentquery.v1.annotations.scanner.data.TableMetadata;
import org.checkerframework.checker.nullness.qual.NonNull;

import static fluentquery.v1.utils.TextUtils.camelCaseToSnakeCase;

/** ClassValue-backed cache of normalized table names for annotated entities. */
public class TypeNameCache {

    private TypeNameCache() {}

    private static final ClassValue<String> CACHE = new ClassValue<>() {
        @Override
        protected String computeValue(@NonNull Class<?> type) {
            TableMetadata table = TableScanner.INSTANCE.scan(type);

            if (table == null)
                throw new IllegalArgumentException("There is no scanned @Table annotation in the class.");

            String name = table.name();

            return name.isBlank()
                    ? camelCaseToSnakeCase(type.getSimpleName())
                    : camelCaseToSnakeCase(table.name());
        }
    };

    /** Returns the table name from {@code @Table}, or the entity class name if blank. */
    public static String getTableName(Class<?> cl) {
        return CACHE.get(cl);
    }

}
