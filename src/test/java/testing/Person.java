package testing;

import fluentquery.v1.annotations.Column;
import fluentquery.v1.annotations.JoinColumn;
import fluentquery.v1.annotations.Table;
import fluentquery.v1.annotations.cardinality.ManyToOne;
import lombok.ToString;

/** Annotated entity fixture matching the {@code people} table. */
@Table(name = "people")
@ToString
public class Person {

    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "age")
    private Integer age;

    @Column(name = "department_id")
    private Long departmentId;

    @ManyToOne
    @JoinColumn(name = "department_id", referencedColumnName = "id")
    private Department department;
}
