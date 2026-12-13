package fluentquery.v1.reader.reflect;


import java.util.Map;

public interface Resolver<T> {

    T resolve(Class<?> cl);

}
