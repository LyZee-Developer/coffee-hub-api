package com.coffeehub.model.generator;

import com.coffeehub.model.Employee;
import java.util.EnumSet;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import org.hibernate.generator.EventTypeSets;

/**
 * Builds the employee code on insert: id 1090 becomes "EMP1090" (owner's choice 2026-12-20).
 * Hibernate takes the id from the sequence first, then calls this while it prepares the INSERT, so the code is
 * written in the same statement. It runs on insert only, so the code never changes afterwards.
 */
public class EmployeeCodeGenerator implements BeforeExecutionGenerator {

    @Override
    public Object generate(SharedSessionContractImplementor session, Object owner, Object currentValue,
            EventType eventType) {
        Employee employee = (Employee) owner;
        return Employee.EMPLOYEE_CODE_PREFIX + employee.getId();
    }

    @Override
    public EnumSet<EventType> getEventTypes() {
        return EventTypeSets.INSERT_ONLY;
    }
}
