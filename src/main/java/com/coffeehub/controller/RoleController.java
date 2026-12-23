package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.RolePermissionsResponse;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.service.RolePermissionService;
import com.coffeehub.service.RoleService;
import com.coffeehub.vo.permission.RolePermissionsRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.ROLES)
public class RoleController {

    private final RoleService roleService;
    private final RolePermissionService rolePermissionService;

    @GetMapping("/options")
    public ResponseEntity<ApiResponse<List<RoleSummary>>> options() {
        return ResponseEntity.ok(ApiResponse.success(roleService.findOptions()));
    }

    @GetMapping("/{id}/permissions")
    public ResponseEntity<ApiResponse<RolePermissionsResponse>> getPermissions(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(rolePermissionService.findByRoleId(id)));
    }

    @PutMapping("/{id}/permissions")
    public ResponseEntity<ApiResponse<RolePermissionsResponse>> replacePermissions(@PathVariable Long id,
            @Valid @RequestBody RolePermissionsRequest request) {
        RolePermissionsResponse replaced = rolePermissionService.replace(id, request);
        return ResponseEntity.ok(ApiResponse.success(replaced));
    }
}
