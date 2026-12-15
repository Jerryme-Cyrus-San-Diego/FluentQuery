package fluentquery.v1.reader.reflect;

/*
    TODO: Use its subclasses in the centralized method for invoking everything.
          This shit is still does not make any sense to me yet, but I get the flow
          of what I am doing, it is just hard for me to get the caveats for everything.
          As much as I want to go for every details of the refactor, I might not be able
 */
public interface Resolver<T> {

    T resolve(Class<?> cl);

}
