package fluentquery.v1.annotations.scanner.data;

/** Marker contract for immutable values returned by annotation scanners. */
public interface AnnotationMetadata {

    /** Sentinel representing an element that has no matching annotation. */
    AnnotationMetadata NONE = new AnnotationMetadata() {};

}
