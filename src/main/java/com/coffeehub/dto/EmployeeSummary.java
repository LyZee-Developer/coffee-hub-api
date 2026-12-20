package com.coffeehub.dto;

import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeSummary {

    private Long id;
    private String employeeCode;
    private String fullName;
    private String fullNameEn;
    private String username;
    private RoleSummary role;

    /** Reads the employee and role through the account; the repository query fetches both in one go. */
    public static EmployeeSummary from(UserAccount account) {
        Employee employee = account.getEmployee();
        return new EmployeeSummary(employee.getId(), employee.getEmployeeCode(), employee.getFullName(),
                employee.getFullNameEn(), account.getUsername(), RoleSummary.from(employee.getRole()));
    }
}
