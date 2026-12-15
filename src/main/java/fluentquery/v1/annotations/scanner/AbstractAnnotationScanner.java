package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.scanner.data.AnnotationMetadata;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Member;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An abstract class for scanning annotated elements (fields, classes, methods)
 * @param <T> metadata carriers
 * @param <R> annotated elements
 */
public abstract class AbstractAnnotationScanner<T extends AnnotationMetadata, R extends AnnotatedElement> {

    private final ClassValue<Map<AnnotatedElement, AnnotationMetadata>> cache = new ClassValue<>() {
        @Override
        protected Map<AnnotatedElement, AnnotationMetadata> computeValue(@NonNull Class<?> type) {
            return new ConcurrentHashMap<>();
        }
    };

    /**
     * Scans the annotation for the target AnnotatedElement
     * @param target the annotated element
     * @return the dedicated record for the annotation's metadata
     */
    public abstract T scan(R target);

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
