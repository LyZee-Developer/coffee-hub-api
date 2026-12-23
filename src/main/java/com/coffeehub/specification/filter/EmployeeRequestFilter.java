package com.coffeehub.specification.filter;

/** Query parameters of {@code GET /employees}; every one is optional. */
public record EmployeeRequestFilter(String q, Long roleId, Long branchId, Boolean active, Boolean hasLogin) {
}
