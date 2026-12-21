package fluentquery.v1.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TextUtilsTest {

    @Test
    void formatsClausesAndNestedSelectsWithoutChangingQuotedText() {
        String query = "select \"where\", \"from\" from \"order\" as \"t\" "
                + "where \"t\".\"name\" = 'AND WHERE' and \"t\".\"id\" in "
                + "(select \"x\".\"id\" from \"table\" as \"x\" where \"x\".\"ok\" = ?)";

        assertEquals(
                "select \"where\", \"from\"\n"
                        + "from \"order\" as \"t\"\n"
                        + "where \"t\".\"name\" = 'AND WHERE'\n"
                        + "    and \"t\".\"id\" in (\n"
                        + "    select \"x\".\"id\"\n"
                        + "    from \"table\" as \"x\"\n"
                        + "    where \"x\".\"ok\" = ?\n"
                        + ")",
                TextUtils.formatQuery(query)
        );
    }

    @Test
    void rejectsNullQuery() {
        assertThrows(NullPointerException.class, () -> TextUtils.formatQuery(null));
    }

    @Test
    void formatsJoinsAndPaginationAsSeparateClauses() {
        assertEquals(
                "select \"p\".\"id\"\n"
                        + "from \"people\" as \"p\"\n"
                        + "inner join \"departments\" as \"d\"\n"
                        + "    on \"p\".\"department_id\" = \"d\".\"id\"\n"
                        + "where \"d\".\"name\" = ?\n"
                        + "limit ?\n"
                        + "offset ?",
                TextUtils.formatQuery("select \"p\".\"id\" from \"people\" as \"p\" "
                        + "inner join \"departments\" as \"d\" "
                        + "on \"p\".\"department_id\" = \"d\".\"id\" "
                        + "where \"d\".\"name\" = ? limit ? offset ?")
        );
    }
}
