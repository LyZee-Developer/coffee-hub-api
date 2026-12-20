package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.BranchService;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.branch.BranchStatusRequest;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Owner only (contract 2); {@code SecurityConfig} repeats the rule per URL so the 403 comes before body validation.
 * The business always comes from the session, never from the request.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.BRANCHES)
//@PreAuthorize("hasRole('OWNER')")
public class BranchController {

    private final BranchService branchService;

    @GetMapping
    public PageResponse<BranchResponse> index(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid BranchRequestFilter filter) {
        return branchService.findAll(user, filter);
    }

    @GetMapping("/{id}")
    public BranchResponse getOne(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return branchService.findById(user, id);
    }

    @PostMapping
    public ResponseEntity<BranchResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BranchRequest request) {
        BranchResponse created = branchService.create(user, request);
        return ResponseEntity.created(URI.create(ApiUrlConstant.BRANCHES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public BranchResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
            @Valid @RequestBody BranchRequest request) {
        return branchService.update(user, id, request);
    }

    @PatchMapping("/{id}/status")
    public BranchResponse changeStatus(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
            @Valid @RequestBody BranchStatusRequest request) {
        return branchService.changeStatus(user, id, request);
    }
}
