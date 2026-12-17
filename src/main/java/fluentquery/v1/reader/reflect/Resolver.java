package fluentquery.v1.reader.reflect;

/** Strategy interface for resolving an entity class to metadata of type {@code T}. */
public interface Resolver<T> {

    /** Resolves metadata for the supplied entity class. */
    T resolve(Class<?> cl);

}
