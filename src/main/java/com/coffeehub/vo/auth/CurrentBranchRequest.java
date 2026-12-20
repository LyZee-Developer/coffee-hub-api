package com.coffeehub.vo.auth;

import com.coffeehub.constant.AuthConstant;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CurrentBranchRequest(
        @NotNull(message = AuthConstant.BRANCH_REQUIRED)
        @Positive(message = AuthConstant.BRANCH_INVALID) Long branchId) {
}
