package testing;

import fluentquery.v1.annotations.Table;

@Table(name = "people")
public class Person {


    private Long id;

    private String name;

    private Integer age;

    private Integer nameOfTheHuman;

}
