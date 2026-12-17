package fluentquery.v1.utils;

import java.util.List;

/** Collection helpers used to enforce immutability in query models. */
public final class ListUtils {
    
    private ListUtils() {}
    
    /** Returns an unmodifiable snapshot of the supplied list. */
    public static <T> List<T> toUnmodifiableList(List<T> list) {
        return list
                .stream()
                .toList();
    }
    
}
