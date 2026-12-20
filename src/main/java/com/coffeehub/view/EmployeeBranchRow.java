package com.coffeehub.view;

/** A branch assigned to an employee, with the employee id to group the page's rows by. */
public record EmployeeBranchRow(Long employeeId, Long branchId, String branchCode, String branchName) {
}
