package com.coffeehub.model.generator;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.enumeration.Gender;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import org.hibernate.generator.EventType;
import org.hibernate.generator.EventTypeSets;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EmployeeCodeGeneratorTest {

    private final EmployeeCodeGenerator generator = new EmployeeCodeGenerator();

    @Test
    void generate_buildsTheCodeFromTheId() {
        Employee employee = new Employee(new Role("CASHIER", "អ្នកគិតលុយ"), "សុខា", Gender.FEMALE);
        ReflectionTestUtils.setField(employee, "id", 1090L);

        Object code = generator.generate(null, employee, null, EventType.INSERT);

        assertThat(code).isEqualTo("EMP1090");
    }

    @Test
    void runsOnInsertOnly_soTheCodeNeverChanges() {
        assertThat(generator.getEventTypes()).isEqualTo(EventTypeSets.INSERT_ONLY);
    }
}
