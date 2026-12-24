package com.coffeehub.dto;

import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One login to pick from (user-permission-api-design.md, 3.1). {@code fullNameEn} may be null. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserAccountSummary {

    private Long id;
    private String username;
    private String fullName;
    private String fullNameEn;
    private String roleCode;

    public static UserAccountSummary from(UserAccount account) {
        Employee employee = account.getEmployee();
        return new UserAccountSummary(
                account.getId(),
                account.getUsername(),
                employee.getFullName(),
                employee.getFullNameEn(),
                employee.getRoleCode());
    }
}
