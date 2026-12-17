package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.scanner.data.AnnotationMetadata;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Member;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Caches annotation metadata per declaring class for reflection-based scanners. */
public abstract class AbstractAnnotationScanner<T extends AnnotationMetadata, R extends AnnotatedElement> {

    private final ClassValue<Map<AnnotatedElement, AnnotationMetadata>> cache = new ClassValue<>() {
        @Override
        protected Map<AnnotatedElement, AnnotationMetadata> computeValue(@NonNull Class<?> type) {
            return new ConcurrentHashMap<>();
        }
    };

    /** Extracts metadata from an annotated element, or returns {@code null} if absent. */
    public abstract T scan(R target);

    /** Returns cached metadata for the element, preserving absence as {@code null}. */
    @SuppressWarnings("unchecked")
    public final T provideMetadata(R target) {
        Class<?> owner = resolveOwner(target);
        Map<AnnotatedElement, AnnotationMetadata> elementMap = cache.get(owner);

        // Atomically compute and store the scan result if absent
        AnnotationMetadata cached = elementMap.computeIfAbsent(target, key -> {
            T scanned = scan((R) key);

            return (scanned != null) ? scanned : AnnotationMetadata.NONE;
        });

        return (cached == AnnotationMetadata.NONE) ? null : (T) cached;
    }

    private Class<?> resolveOwner(R target) {
        if (target instanceof Class<?> clazz) {
            return clazz;
        }

        if (target instanceof Member member) {
            return member.getDeclaringClass();
        }

        throw new IllegalArgumentException("Unsupported AnnotatedElement: " + target);
    }


}
