package com.coffeehub.dto;

import com.coffeehub.enumeration.EmployeeRole;
import java.time.Instant;
import java.util.List;

public record EmployeeResponse(Long id, String fullName, String email, String phone, EmployeeRole role,
                               boolean active, List<BranchSummary> branches, EmployeeLoginResponse login,
                               Instant createdAt, Instant updatedAt) {
}
