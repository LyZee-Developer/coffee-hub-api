package com.coffeehub.service;

import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.common.StatusRequest;
import org.springframework.data.domain.Pageable;

public interface BranchService {

    PageResponse<BranchResponse> findAll(BranchRequestFilter filter, Pageable pageable);

    BranchResponse findById(Long id);

    BranchResponse create(BranchRequest request);

    BranchResponse update(Long id, BranchRequest request);

    BranchResponse changeStatus(Long id, StatusRequest request);
}
