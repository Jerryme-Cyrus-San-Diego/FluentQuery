package fluentquery.v1.utils;

import java.util.Objects;
import java.util.regex.Pattern;

/** String transformations shared by entity and column metadata resolution. */
public final class TextUtils {

    private static final Pattern SNAKE_CASE_PATTERN = Pattern.compile("([A-Z]+)([A-Z][a-z])");
    private static final Pattern CAMEL_CASE_PATTERN = Pattern.compile("([a-z\\d])([A-Z])");

    private TextUtils() {}

    /** Converts a non-blank camel-case or Pascal-case identifier to snake case. */
    public static String camelCaseToSnakeCase(String s) {
        Objects.requireNonNull(s, "String parameter cannot be null");

        if (s.isBlank()) {
            throw new IllegalArgumentException("String parameter is blank");
        }

        String step1 = SNAKE_CASE_PATTERN.matcher(s).replaceAll("$1_$2");

        return CAMEL_CASE_PATTERN.matcher(step1).replaceAll("$1_$2").toLowerCase();

    }

}
