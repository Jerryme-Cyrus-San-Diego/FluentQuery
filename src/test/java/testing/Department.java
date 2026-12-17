package testing;

import fluentquery.v1.annotations.Column;
import fluentquery.v1.annotations.Table;
import lombok.ToString;

/** Annotated entity fixture matching the {@code departments} table. */
@Table(name = "departments")
@ToString
public class Department {

    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "address")
    private String address;
}
