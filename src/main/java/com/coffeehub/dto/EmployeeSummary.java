package com.coffeehub.dto;

import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;

public record EmployeeSummary(Long id, String employeeCode, String fullName, String fullNameEn, String username,
                              RoleSummary role) {

    /** Reads the employee and role through the account; the repository query fetches both in one go. */
    public static EmployeeSummary from(UserAccount account) {
        Employee employee = account.getEmployee();
        return new EmployeeSummary(employee.getId(), employee.getEmployeeCode(), employee.getFullName(),
                employee.getFullNameEn(), account.getUsername(), RoleSummary.from(employee.getRole()));
    }
}
