package fluentquery.v1.reader.reflect;

public interface Resolver<T> {

    T resolve(Class<?> cl);

}
