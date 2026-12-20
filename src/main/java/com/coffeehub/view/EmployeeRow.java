package com.coffeehub.view;

import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import java.time.Instant;

/**
 * One row of the employee list: the employee plus the login state of the 1:1 account. The account columns are
 * null when the employee has no account (should not happen). Boxed types because Hibernate matches the
 * constructor expression of the list query against them.
 */
public record EmployeeRow(Long id, String fullName, String email, String phone, EmployeeRole role, Boolean active,
                          Instant createdAt, Instant updatedAt, Boolean enabled, Instant lockedUntil,
                          Boolean mustChangePassword, Instant lastLoginAt) {

    public static EmployeeRow of(Employee employee, UserAccount account) {
        return new EmployeeRow(employee.getId(), employee.getFullName(), employee.getEmail(), employee.getPhone(),
                employee.getRole(), employee.isActive(), employee.getCreatedAt(), employee.getUpdatedAt(),
                account == null ? null : account.isEnabled(),
                account == null ? null : account.getLockedUntil(),
                account == null ? null : account.isMustChangePassword(),
                account == null ? null : account.getLastLoginAt());
    }
}
