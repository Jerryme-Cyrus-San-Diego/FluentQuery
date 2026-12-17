package fluentquery.v1.annotations.scanner;

import fluentquery.v1.annotations.JoinColumn;
import fluentquery.v1.annotations.scanner.data.JoinColumnMetadata;

import java.lang.reflect.Field;

/** Extracts join-column metadata from relationship fields. */
public class JoinColumnScanner extends AbstractAnnotationScanner<JoinColumnMetadata, Field> {

    /** Singleton scanner for join-column annotations. */
    public static final JoinColumnScanner INSTANCE = new JoinColumnScanner();

    private JoinColumnScanner() {}

    /** Returns the local and referenced column names, or {@code null} if absent. */
    @Override
    public JoinColumnMetadata scan(Field target) {
        JoinColumn joinColumn = target.getAnnotation(JoinColumn.class);
        return joinColumn == null
                ? null
                : new JoinColumnMetadata(joinColumn.name(), joinColumn.referencedColumnName());
    }
}
