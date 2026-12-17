package fluentquery.v1.reader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable SQL fragment and the values corresponding to its placeholders. */
public record SqlFragment(String sql, List<Object> parameters) {

    public SqlFragment {
        parameters = Collections.unmodifiableList(new ArrayList<>(parameters));
    }
}
