package fluentquery.v1.reader.reflect.cache;

import fluentquery.v1.annotations.Column;
import fluentquery.v1.annotations.JoinColumn;
import fluentquery.v1.annotations.cardinality.ManyToMany;
import fluentquery.v1.annotations.cardinality.ManyToOne;
import fluentquery.v1.annotations.cardinality.OneToMany;
import fluentquery.v1.annotations.cardinality.OneToOne;
import fluentquery.v1.reader.reflect.FieldResolver;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;

class EntityFieldCacheTest {

    private final FieldResolver resolver = new FieldResolver();

    @Test
    void resolvesMappedColumnNamesSeparatelyFromJavaFieldNames() {
        Map<String, Field> columns = resolver.getValue(CacheEntity.class);
        Map<String, Field> javaFields = resolver.getFieldCache(CacheEntity.class);

        assertEquals(List.of("db_display_label", "department_id", "external_code"), List.copyOf(columns.keySet()));
        assertEquals(List.of("display_name", "department_id", "external_code"), List.copyOf(javaFields.keySet()));
        assertSame(CacheEntity.class, columns.get("db_display_label").getDeclaringClass());
        assertEquals("displayName", columns.get("db_display_label").getName());
        assertEquals("displayName", javaFields.get("display_name").getName());
        assertEquals(
                List.of("displayName", "departmentId", "externalCode"),
                resolver.resolve(CacheEntity.class).stream().map(Field::getName).toList()
        );
    }

    @Test
    void excludesStaticSyntheticAndRelationshipFieldsFromBothCaches() {
        Map<String, Field> columns = resolver.getValue(CacheEntity.class);
        Map<String, Field> javaFields = resolver.getFieldCache(CacheEntity.class);

        assertFalse(columns.containsValue(field(CacheEntity.class, "staticField")));
        assertFalse(javaFields.containsValue(field(CacheEntity.class, "staticField")));
        for (String relationship : List.of(
                "manyToOne", "oneToOne", "oneToMany", "manyToMany", "joinColumnOnly"
        )) {
            Field field = field(CacheEntity.class, relationship);
            assertFalse(columns.containsValue(field), relationship);
            assertFalse(javaFields.containsValue(field), relationship);
        }

        assertEquals(List.of("value"), resolver.resolve(NonStaticEntity.class)
                .stream().map(Field::getName).toList());
        assertFalse(resolver.getValue(NonStaticEntity.class).containsKey("this$0"));
    }

    @Test
    void cachesAreReusedAndReturnedCollectionsAreImmutable() {
        Map<String, Field> columns = resolver.getValue(CacheEntity.class);
        Map<String, Field> javaFields = resolver.getFieldCache(CacheEntity.class);
        List<Field> fields = resolver.resolve(CacheEntity.class);

        assertSame(columns, EntityFieldCache.getCachedValue(CacheEntity.class));
        assertSame(javaFields, EntityFieldCache.add(CacheEntity.class));
        assertThrows(UnsupportedOperationException.class, () -> columns.clear());
        assertThrows(UnsupportedOperationException.class, () -> javaFields.clear());
        assertThrows(UnsupportedOperationException.class, () -> fields.clear());
    }

    @Test
    void emptyEntityProducesEmptyCaches() {
        assertTrue(resolver.getValue(EmptyEntity.class).isEmpty());
        assertTrue(resolver.getFieldCache(EmptyEntity.class).isEmpty());
        assertTrue(resolver.resolve(EmptyEntity.class).isEmpty());
    }

    @Test
    void initializesJavaFieldCacheSafelyForConcurrentCallers() throws Exception {
        int callers = 8;
        CountDownLatch ready = new CountDownLatch(callers);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(callers);
        try {
            List<Future<Map<String, Field>>> results = new ArrayList<>();
            for (int i = 0; i < callers; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new TimeoutException("Timed out waiting to start cache lookup");
                    }
                    return EntityFieldCache.add(ConcurrentEntity.class);
                }));
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS), "All cache lookups should be ready");
            start.countDown();
            Map<String, Field> firstResult = results.getFirst().get(5, TimeUnit.SECONDS);
            assertEquals(List.of("account_id"), List.copyOf(firstResult.keySet()));
            for (Future<Map<String, Field>> result : results) {
                assertSame(firstResult, result.get(5, TimeUnit.SECONDS));
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private static Field field(Class<?> type, String name) {
        try {
            return type.getDeclaredField(name);
        } catch (NoSuchFieldException exception) {
            throw new AssertionError(exception);
        }
    }

    private static final class CacheEntity {
        @Column(name = "dbDisplayLabel")
        private String displayName;

        private Long departmentId;

        @Column(name = "")
        private String externalCode;

        private static String staticField;

        @ManyToOne
        @JoinColumn(name = "many_to_one_id", referencedColumnName = "id")
        private RelatedEntity manyToOne;

        @OneToOne
        private RelatedEntity oneToOne;

        @OneToMany
        private RelatedEntity oneToMany;

        @ManyToMany
        private RelatedEntity manyToMany;

        @JoinColumn(name = "join_only_id", referencedColumnName = "id")
        private RelatedEntity joinColumnOnly;
    }

    private static final class RelatedEntity {}

    private static final class EmptyEntity {}

    private static final class ConcurrentEntity {
        private Long accountId;
    }

    private final class NonStaticEntity {
        private String value;
    }
}
