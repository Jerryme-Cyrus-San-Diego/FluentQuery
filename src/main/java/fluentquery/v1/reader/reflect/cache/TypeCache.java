package fluentquery.v1.reader.reflect.cache;

import fluentquery.v1.annotations.scanner.TableScanner;
import fluentquery.v1.annotations.scanner.data.TableMetadata;
import lombok.RequiredArgsConstructor;
import org.checkerframework.checker.nullness.qual.NonNull;

import static fluentquery.v1.utils.TextUtils.camelCaseToSnakeCase;

@RequiredArgsConstructor
public class TypeCache {

    private static final ClassValue<String> CACHE = new ClassValue<>() {
        @Override
        protected String computeValue(@NonNull Class<?> type) {
            TableMetadata table = TableScanner.INSTANCE.scan(type);

            return camelCaseToSnakeCase(table.name());
        }
    };

    public static String getTableName(Class<?> cl) {
        return CACHE.get(cl);
    }

}
