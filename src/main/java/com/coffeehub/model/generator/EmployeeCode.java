package com.coffeehub.model.generator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.hibernate.annotations.ValueGenerationType;

/** Put on {@code Employee.employeeCode}: Hibernate fills it with "EMP" + id when the employee is inserted. */
@ValueGenerationType(generatedBy = EmployeeCodeGenerator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface EmployeeCode {
}
