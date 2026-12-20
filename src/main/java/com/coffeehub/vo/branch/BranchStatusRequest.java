package com.coffeehub.vo.branch;

import com.coffeehub.constant.BranchConstant;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PATCH /api/v1/branches/{id}/status} (contract 4.5). */
public record BranchStatusRequest(@NotNull(message = BranchConstant.ACTIVE_REQUIRED) Boolean active) {
}
