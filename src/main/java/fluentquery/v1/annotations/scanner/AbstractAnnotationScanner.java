package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.scanner.data.AnnotationMetadata;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;

public abstract class AbstractAnnotationScanner<T extends Annotation, R extends AnnotatedElement> {

    private static final ClassValue<AnnotationMetadata> ANNOTATION_CACHE = new ClassValue<>() {
        @Override
        protected AnnotationMetadata computeValue(Class<?> type) {
            return null;
        }
    };

    protected abstract T scan(R target);

    public abstract AnnotationMetadata provideMetadata(R target);


}
