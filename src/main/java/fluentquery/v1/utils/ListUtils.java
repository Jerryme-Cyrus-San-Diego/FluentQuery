package fluentquery.v1.utils;

import java.util.List;

public final class ListUtils {
    
    private ListUtils() {}
    
    public static <T> List<T> toUnmodifiableList(List<T> list) {
        return list
                .stream()
                .toList();
    }
    
}
