package com.coffeehub.repository;

import com.coffeehub.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /** lower() on both sides so the query can use the unique index uk_employees_employee_code_lower. */
    @Query("select count(e) > 0 from Employee e where lower(e.employeeCode) = lower(:employeeCode)")
    boolean existsByEmployeeCodeIgnoringCase(@Param("employeeCode") String employeeCode);
}
