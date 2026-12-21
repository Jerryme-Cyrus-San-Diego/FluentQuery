package fluentquery.v1.reader;

import fluentquery.v1.annotations.JoinColumn;
import fluentquery.v1.annotations.cardinality.ManyToMany;
import fluentquery.v1.annotations.cardinality.ManyToOne;
import fluentquery.v1.annotations.cardinality.OneToMany;
import fluentquery.v1.annotations.cardinality.OneToOne;
import fluentquery.v1.clause.ColumnRef;
import fluentquery.v1.reader.reflect.FieldResolver;
import fluentquery.v1.utils.TextUtils;
import lombok.RequiredArgsConstructor;

import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.Map;

/** Resolves projected Java fields to safely quoted SQL column references. */
@RequiredArgsConstructor
public class ColumnReader implements ClauseReader<ColumnRef> {

    private final FieldResolver fieldResolver;

    /** Renders the selected mapped columns in the requested projection order. */
    @Override
    public String read(ColumnRef clause) {
        return read(clause, false);
    }

    /** Renders the selected mapped columns with labels prefixed by their table alias. */
    public String readAliased(ColumnRef clause) {
        return read(clause, true);
    }

    private String read(ColumnRef clause, boolean includeAlias) {
        var fieldCache = fieldResolver.getFieldCache(clause.entityReference()); // Java field name -> Field
        var columnCache = fieldResolver.getValue(clause.entityReference());     // SQL col name -> Field
        var included = clause.columnsToInclude();
        String alias = clause.tableAlias();
        if (included.isEmpty()) {
            throw new IllegalArgumentException("At least one entity field must be selected");
        }

        Map<java.lang.reflect.Field, String> fieldToColumn = new HashMap<>();
        columnCache.forEach((columnName, field) -> fieldToColumn.put(field, columnName));

        return included.stream()
                .map(javaName -> {
                    String snakeName = TextUtils.camelCaseToSnakeCase(javaName);
                    var field = fieldCache.get(snakeName);
                    if (field == null) {
                        boolean relationship = java.util.Arrays.stream(clause.entityReference().getDeclaredFields())
                                .filter(candidate ->
                                        TextUtils.camelCaseToSnakeCase(candidate.getName()).equals(snakeName))
                                .anyMatch(candidate -> candidate.isAnnotationPresent(JoinColumn.class)
                                        || candidate.isAnnotationPresent(OneToOne.class)
                                        || candidate.isAnnotationPresent(OneToMany.class)
                                        || candidate.isAnnotationPresent(ManyToOne.class)
                                        || candidate.isAnnotationPresent(ManyToMany.class));
                        if (relationship) {
                            throw new IllegalArgumentException("Relationship field \"" + javaName
                                    + "\" cannot be selected as a scalar column. Select the related entity's "
                                    + "columns with its table alias instead.");
                        }
                        throw new IllegalArgumentException(
                                "Field with name \"" + javaName + "\" does not exist. Must be a typo."
                        );
                    }
                    String columnName = fieldToColumn.get(field);
                    if (columnName == null) {
                        throw new IllegalArgumentException("Field \"" + javaName + "\" has no mapped column.");
                    }
                    String reference = SqlIdentifier.quote(alias) + "." + SqlIdentifier.quote(columnName);
                    // Alias-prefixed labels keep identically named columns from joined tables distinct.
                    return includeAlias
                            ? reference + " as " + SqlIdentifier.quote(alias + "__" + columnName)
                            : reference;
                })
                .collect(Collectors.joining(", "));
    }
}
