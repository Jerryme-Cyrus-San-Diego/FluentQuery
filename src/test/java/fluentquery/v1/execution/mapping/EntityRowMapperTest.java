package fluentquery.v1.execution.mapping;

import org.junit.jupiter.api.Test;
import fluentquery.v1.annotations.JoinColumn;
import fluentquery.v1.annotations.Table;
import fluentquery.v1.annotations.cardinality.ManyToOne;
import testing.Person;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests entity construction and scalar field hydration from result-set columns. */
class EntityRowMapperTest {

    private final EntityRowMapper mapper = new EntityRowMapper();

    @Test
    void mapsSelectedColumnsAndLeavesUnselectedFieldsUnset() throws Exception {
        ResultSet row = resultSet(
                new String[]{"id", "name", "age"},
                new Object[]{42L, null, 36}
        );

        Person person = mapper.mapCurrentRow(row, Person.class);

        assertEquals(42L, fieldValue(person, "id"));
        assertNull(fieldValue(person, "name"));
        assertEquals(36, fieldValue(person, "age"));
    }

    @Test
    void mapsPrimitiveValuesAndUsesPrivateNoArgumentConstructor() throws Exception {
        ResultSet row = resultSet(new String[]{"score"}, new Object[]{12L});

        PrivateEntity entity = mapper.mapCurrentRow(row, PrivateEntity.class);

        assertEquals(12, fieldValue(entity, "score"));
    }

    @Test
    void ignoresUnknownResultColumns() throws Exception {
        ResultSet row = resultSet(
                new String[]{"unrelated", "id"},
                new Object[]{"ignored", 5L}
        );

        Person person = mapper.mapCurrentRow(row, Person.class);

        assertEquals(5L, fieldValue(person, "id"));
    }

    @Test
    void doesNotPopulateRelationshipFieldsDuringScalarMapping() throws Exception {
        ResultSet row = resultSet(
                new String[]{"id", "related_id"},
                new Object[]{5L, 9L}
        );

        RelationshipEntity entity = mapper.mapCurrentRow(row, RelationshipEntity.class);

        assertEquals(5L, fieldValue(entity, "id"));
        assertNull(fieldValue(entity, "related"));
    }

    private static Object fieldValue(Object instance, String name) throws Exception {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static ResultSet resultSet(String[] labels, Object[] values) {
        ResultSetMetaData metadata = (ResultSetMetaData) Proxy.newProxyInstance(
                ResultSetMetaData.class.getClassLoader(),
                new Class<?>[]{ResultSetMetaData.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getColumnCount" -> labels.length;
                    case "getColumnLabel", "getColumnName" -> labels[(int) args[0] - 1];
                    default -> defaultValue(method.getReturnType());
                }
        );
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMetaData" -> metadata;
                    case "getObject" -> values[(int) args[0] - 1];
                    default -> defaultValue(method.getReturnType());
                }
        );
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        if (type == char.class) return '\0';
        return null;
    }

    static class PrivateEntity {
        private int score;

        private PrivateEntity() {}
    }

    @Table(name = "relationship_entities")
    static class RelationshipEntity {
        @fluentquery.v1.annotations.Column(name = "id")
        private Long id;

        @ManyToOne
        @JoinColumn(name = "related_id", referencedColumnName = "id")
        private RelatedEntity related;
    }

    @Table(name = "related_entities")
    static class RelatedEntity {}
}
