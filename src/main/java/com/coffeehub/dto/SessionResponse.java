package com.coffeehub.dto;

import java.util.List;

public record SessionResponse(EmployeeSummary employee, BusinessSummary business,
                              List<BranchSummary> branches, BranchSummary currentBranch,
                              boolean passwordChangeRequired) {
}
