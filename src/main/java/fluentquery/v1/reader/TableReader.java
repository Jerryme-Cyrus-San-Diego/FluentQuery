package fluentquery.v1.reader;

import fluentquery.v1.clause.TableRef;
import fluentquery.v1.reader.reflect.TypeResolver;
import lombok.RequiredArgsConstructor;

/** Resolves entity classes to table names and safely quotes table aliases. */
@RequiredArgsConstructor
public class TableReader implements ClauseReader<TableRef> {

    private final TypeResolver typeResolver;

    /** Renders a table reference and optional alias. */
    @Override
    public String read(TableRef clause) {
        StringBuilder table = new StringBuilder(SqlIdentifier.quote(typeResolver.resolve(clause.classReference())));

        String alias = clause.alias();

        if (alias != null && !alias.isBlank()) {
            table.append(" as ").append(SqlIdentifier.quote(alias));
        }

        return table.toString();
    }
}
