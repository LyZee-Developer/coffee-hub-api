package com.coffeehub.dto;

import com.coffeehub.enumeration.EmployeeRole;

public record EmployeeSummary(Long id, String fullName, String email, String phone, EmployeeRole role) {
}
