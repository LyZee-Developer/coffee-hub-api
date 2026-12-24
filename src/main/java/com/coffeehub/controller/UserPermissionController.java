package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.UserPermissionsResponse;
import com.coffeehub.service.UserPermissionService;
import com.coffeehub.vo.permission.CreateUserPermissionsRequest;
import com.coffeehub.vo.permission.UpdateUserPermissionsRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.USER_PERMISSIONS)
public class UserPermissionController {

    private final UserPermissionService userPermissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserPermissionsResponse>>> index(@RequestParam(name = "q", required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success(userPermissionService.findAll(search)));
    }

    @GetMapping("/{userAccountId}")
    public ResponseEntity<ApiResponse<UserPermissionsResponse>> getOne(@PathVariable Long userAccountId) {
        return ResponseEntity.ok(ApiResponse.success(userPermissionService.findByUserAccountId(userAccountId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserPermissionsResponse>> create(@Valid @RequestBody CreateUserPermissionsRequest request) {
        UserPermissionsResponse created = userPermissionService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created));
    }

    @PutMapping("/{userAccountId}")
    public ResponseEntity<ApiResponse<UserPermissionsResponse>> replace(@PathVariable Long userAccountId,
            @Valid @RequestBody UpdateUserPermissionsRequest request) {
        UserPermissionsResponse replaced = userPermissionService.replace(userAccountId, request);
        return ResponseEntity.ok(ApiResponse.success(replaced));
    }
}
