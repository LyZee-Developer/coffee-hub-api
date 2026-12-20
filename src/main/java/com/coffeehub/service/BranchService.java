package com.coffeehub.service;

import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.branch.BranchStatusRequest;

/**
 * Branch management for the owner (Feature 3). Every method is limited to the business of {@code actor}; an id of
 * another business is reported as {@code ResourceNotFoundException}.
 */
public interface BranchService {

    PageResponse<BranchResponse> findAll(AuthenticatedUser actor, BranchRequestFilter filter);

    BranchResponse findById(AuthenticatedUser actor, Long id);

    BranchResponse create(AuthenticatedUser actor, BranchRequest request);

    /** Replaces every editable field (contract 4.4). */
    BranchResponse update(AuthenticatedUser actor, Long id, BranchRequest request);

    BranchResponse changeStatus(AuthenticatedUser actor, Long id, BranchStatusRequest request);
}
