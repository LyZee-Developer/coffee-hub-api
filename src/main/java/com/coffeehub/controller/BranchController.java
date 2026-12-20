package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.constant.BranchConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.service.BranchService;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.util.PaginationUtils;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.common.StatusRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.BRANCHES)
public class BranchController {

    private final BranchService branchService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BranchResponse>>> index(BranchRequestFilter filter,
            @PageableDefault(size = PaginationUtils.DEFAULT_SIZE, sort = BranchConstant.DEFAULT_SORT) Pageable pageable) {
        PageResponse<BranchResponse> branches = branchService.findAll(filter, pageable);
        return ResponseEntity.ok(ApiResponse.success(branches));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BranchResponse>> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(branchService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BranchResponse>> create(@Valid @RequestBody BranchRequest request) {
        BranchResponse created = branchService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BranchResponse>> update(@PathVariable Long id,
            @Valid @RequestBody BranchRequest request) {
        BranchResponse updated = branchService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<BranchResponse>> changeStatus(@PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {
        BranchResponse changed = branchService.changeStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(changed));
    }
}
