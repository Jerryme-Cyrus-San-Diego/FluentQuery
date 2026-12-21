package fluentquery.v1.execution.mapping;

import fluentquery.v1.annotations.JoinColumn;
import fluentquery.v1.annotations.cardinality.ManyToMany;
import fluentquery.v1.annotations.cardinality.ManyToOne;
import fluentquery.v1.annotations.cardinality.OneToMany;
import fluentquery.v1.annotations.cardinality.OneToOne;
import fluentquery.v1.clause.ColumnRef;
import fluentquery.v1.clause.Select;
import fluentquery.v1.reader.reflect.cache.EntityFieldCache;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.lang.reflect.Modifier;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static java.util.Objects.requireNonNull;
import static fluentquery.v1.utils.TextUtils.camelCaseToSnakeCase;

/** Maps the current ResultSet row to a mutable entity using its no-argument constructor and @Column fields. */
public class EntityRowMapper {

    /** Creates one entity from the current row, leaving unselected and relationship fields untouched. */
    public <T> T mapCurrentRow(ResultSet resultSet, Class<T> entityType) throws SQLException {
        requireNonNull(resultSet, "ResultSet cannot be null");
        requireNonNull(entityType, "Entity type cannot be null");

        return mapEntity(resultSet, entityType, null, false).entity();
    }

    /** Maps the root entity and explicitly projected to-one relationships in a SELECT query. */
    public <T> T mapCurrentRow(ResultSet resultSet, Class<T> entityType, Select query) throws SQLException {
        requireNonNull(resultSet, "ResultSet cannot be null");
        requireNonNull(entityType, "Entity type cannot be null");
        requireNonNull(query, "Query cannot be null");
        if (query.columns().size() == 1) {
            return mapEntity(resultSet, entityType, null, false).entity();
        }

        // Projection aliases match SQL labels such as p__id and d__name.
        String rootAlias = query.from().alias();
        RowMapping<T> root = mapEntity(resultSet, entityType, rootAlias, true);
        for (ColumnRef projection : query.columns()) {
            if (projection.entityReference() == entityType) {
                continue;
            }

            Field relationship = findRelationship(entityType, projection.entityReference());
            if (relationship == null) {
                continue;
            }
            if (relationship.isAnnotationPresent(OneToMany.class)
                    || relationship.isAnnotationPresent(ManyToMany.class)) {
                throw new SQLException("Collection relationship mapping is not supported: "
                        + entityType.getName() + "." + relationship.getName());
            }
            if (!relationship.isAnnotationPresent(ManyToOne.class)
                    && !relationship.isAnnotationPresent(OneToOne.class)) {
                continue;
            }
            if (!relationship.isAnnotationPresent(JoinColumn.class)) {
                throw new SQLException("Projected relationship requires @JoinColumn: "
                        + entityType.getName() + "." + relationship.getName());
            }

            // A left join returns NULL for every related column when no related row exists.
            RowMapping<?> related = mapEntity(
                    resultSet,
                    projection.entityReference(),
                    projection.tableAlias(),
                    true
            );
            try {
                if (!relationship.canAccess(root.entity())) {
                    relationship.setAccessible(true);
                }
                relationship.set(root.entity(), related.hasNonNullValue() ? related.entity() : null);
            } catch (IllegalAccessException | RuntimeException exception) {
                throw new SQLException("Unable to populate relationship "
                        + entityType.getName() + "." + relationship.getName(), exception);
            }
        }
        return root.entity();
    }

    private <T> RowMapping<T> mapEntity(
            ResultSet resultSet,
            Class<T> entityType,
            String tableAlias,
            boolean aliased
    ) throws SQLException {
        T entity = instantiate(entityType);
        Map<String, Field> fieldsByColumn = EntityFieldCache.getCachedValue(entityType);
        ResultSetMetaData metadata = resultSet.getMetaData();
        Set<Field> populatedFields = new HashSet<>();
        boolean hasNonNullValue = false;

        for (int index = 1; index <= metadata.getColumnCount(); index++) {
            String label = metadata.getColumnLabel(index);
            if (label == null || label.isBlank()) {
                label = metadata.getColumnName(index);
            }
            if (label == null || label.isBlank()) {
                throw new SQLException("Result-set column " + index + " has no label or name");
            }

            String columnLabel = label;
            if (aliased) {
                // Ignore labels owned by other tables and remove this entity's alias prefix.
                String prefix = tableAlias + "__";
                if (!label.startsWith(prefix)) {
                    continue;
                }
                columnLabel = label.substring(prefix.length());
            }

            Field field = fieldsByColumn.get(camelCaseToSnakeCase(columnLabel));
            if (field == null) {
                continue;
            }
            if (!populatedFields.add(field)) {
                throw new SQLException("Result set contains the mapped column more than once: " + label);
            }

            Object value = convertValue(resultSet.getObject(index), field.getType());
            hasNonNullValue |= value != null;
            if (value == null && field.getType().isPrimitive()) {
                throw new SQLException("SQL NULL cannot be assigned to primitive field "
                        + entityType.getName() + "." + field.getName());
            }
            try {
                if (!field.canAccess(entity)) {
                    field.setAccessible(true);
                }
                field.set(entity, value);
            } catch (IllegalAccessException | RuntimeException exception) {
                throw new SQLException("Unable to populate field "
                        + entityType.getName() + "." + field.getName(), exception);
            }
        }
        return new RowMapping<>(entity, hasNonNullValue);
    }

    private Field findRelationship(Class<?> entityType, Class<?> relatedType) throws SQLException {
        Field match = null;
        for (Field field : entityType.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.getType() != relatedType) {
                continue;
            }
            boolean relationshipField = field.isAnnotationPresent(ManyToOne.class)
                    || field.isAnnotationPresent(OneToOne.class)
                    || field.isAnnotationPresent(OneToMany.class)
                    || field.isAnnotationPresent(ManyToMany.class);
            if (!relationshipField) {
                continue;
            }
            if (match != null) {
                // Without relationship-path metadata, two fields of this type cannot be distinguished.
                throw new SQLException("Multiple relationships from " + entityType.getName()
                        + " target " + relatedType.getName()
                        + "; joined projection cannot be assigned unambiguously");
            }
            match = field;
        }
        return match;
    }

    /** Maps every current and subsequent row into a list of entities. */
    public <T> List<T> mapAll(ResultSet resultSet, Class<T> entityType) throws SQLException {
        requireNonNull(resultSet, "ResultSet cannot be null");
        List<T> entities = new ArrayList<>();
        while (resultSet.next()) {
            entities.add(mapCurrentRow(resultSet, entityType));
        }
        return List.copyOf(entities);
    }

    private <T> T instantiate(Class<T> entityType) throws SQLException {
        try {
            Constructor<T> constructor = entityType.getDeclaredConstructor();
            if (!constructor.canAccess(null)) {
                constructor.setAccessible(true);
            }
            return constructor.newInstance();
        } catch (ReflectiveOperationException | RuntimeException exception) {
            throw new SQLException("Entity type must have an accessible no-argument constructor: "
                    + entityType.getName(), exception);
        }
    }

    private Object convertValue(Object value, Class<?> targetType) throws SQLException {
        if (value == null) {
            return null;
        }
        Class<?> boxedType = box(targetType);
        if (boxedType.isInstance(value)) {
            return value;
        }
        if (value instanceof Number number) {
            if (boxedType == Byte.class) return number.byteValue();
            if (boxedType == Short.class) return number.shortValue();
            if (boxedType == Integer.class) return number.intValue();
            if (boxedType == Long.class) return number.longValue();
            if (boxedType == Float.class) return number.floatValue();
            if (boxedType == Double.class) return number.doubleValue();
            if (boxedType == BigInteger.class) return new BigInteger(number.toString());
            if (boxedType == BigDecimal.class) return new BigDecimal(number.toString());
        }
        if (boxedType == LocalDate.class && value instanceof java.sql.Date date) {
            return date.toLocalDate();
        }
        if (boxedType == LocalTime.class && value instanceof java.sql.Time time) {
            return time.toLocalTime();
        }
        if (boxedType == LocalDateTime.class && value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (boxedType == Instant.class && value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (boxedType == UUID.class && value instanceof String text) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException exception) {
                throw new SQLException("Invalid UUID value: " + text, exception);
            }
        }
        if (boxedType.isEnum() && value instanceof String text) {
            try {
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object enumValue = Enum.valueOf((Class<? extends Enum>) boxedType, text);
                return enumValue;
            } catch (IllegalArgumentException exception) {
                throw new SQLException("Invalid enum value for " + boxedType.getName() + ": " + text, exception);
            }
        }
        throw new SQLException("Cannot map value of type " + value.getClass().getName()
                + " to " + targetType.getName());
    }

    private Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == boolean.class) return Boolean.class;
        if (type == byte.class) return Byte.class;
        if (type == short.class) return Short.class;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == float.class) return Float.class;
        if (type == double.class) return Double.class;
        if (type == char.class) return Character.class;
        return type;
    }

    private record RowMapping<T>(T entity, boolean hasNonNullValue) {}
}
