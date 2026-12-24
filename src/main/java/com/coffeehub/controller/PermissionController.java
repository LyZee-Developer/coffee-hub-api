package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.PermissionItemsResponse;
import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.service.PermissionItemService;
import com.coffeehub.service.PermissionService;
import com.coffeehub.specification.filter.PermissionRequestFilter;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.permission.CreatePermissionRequest;
import com.coffeehub.vo.permission.PermissionItemsRequest;
import com.coffeehub.vo.permission.UpdatePermissionRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.PERMISSIONS)
public class PermissionController {

    private final PermissionService permissionService;
    private final PermissionItemService permissionItemService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PermissionResponse>>> index(PermissionRequestFilter filter) {
        return ResponseEntity.ok(ApiResponse.success(permissionService.findAll(filter)));
    }

    @GetMapping("/{code}")
    public ResponseEntity<ApiResponse<PermissionResponse>> getOne(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.success(permissionService.findByCode(code)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PermissionResponse>> create(@Valid @RequestBody CreatePermissionRequest request) {
        PermissionResponse created = permissionService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created));
    }

    @PutMapping("/{code}")
    public ResponseEntity<ApiResponse<PermissionResponse>> update(@PathVariable String code,
            @Valid @RequestBody UpdatePermissionRequest request) {
        PermissionResponse updated = permissionService.update(code, request);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @PatchMapping("/{code}/status")
    public ResponseEntity<ApiResponse<PermissionResponse>> changeStatus(@PathVariable String code,
            @Valid @RequestBody StatusRequest request) {
        PermissionResponse changed = permissionService.changeStatus(code, request);
        return ResponseEntity.ok(ApiResponse.success(changed));
    }

    @GetMapping("/{code}/items")
    public ResponseEntity<ApiResponse<PermissionItemsResponse>> getItems(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.success(permissionItemService.findByPermissionCode(code)));
    }

    @PutMapping("/{code}/items")
    public ResponseEntity<ApiResponse<PermissionItemsResponse>> replaceItems(@PathVariable String code,
            @Valid @RequestBody PermissionItemsRequest request) {
        PermissionItemsResponse replaced = permissionItemService.replace(code, request);
        return ResponseEntity.ok(ApiResponse.success(replaced));
    }
}
