package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.UserAccountResponse;
import com.coffeehub.service.UserAccountService;
import com.coffeehub.vo.useraccount.AccountStatusRequest;
import com.coffeehub.vo.useraccount.CreateUserAccountRequest;
import com.coffeehub.vo.useraccount.ResetPasswordRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** The login of one employee: {@code employeeId} in the path is the employee's id, not the login's. */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.USER_ACCOUNT)
public class UserAccountController {

    private final UserAccountService userAccountService;

    @GetMapping
    public ResponseEntity<ApiResponse<UserAccountResponse>> getOne(@PathVariable Long employeeId) {
        return ResponseEntity.ok(ApiResponse.success(userAccountService.findByEmployeeId(employeeId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserAccountResponse>> create(@PathVariable Long employeeId,
            @Valid @RequestBody CreateUserAccountRequest request) {
        UserAccountResponse created = userAccountService.create(employeeId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@PathVariable Long employeeId,
            @Valid @RequestBody ResetPasswordRequest request) {
        userAccountService.resetPassword(employeeId, request);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PatchMapping("/status")
    public ResponseEntity<ApiResponse<UserAccountResponse>> changeStatus(@PathVariable Long employeeId,
            @Valid @RequestBody AccountStatusRequest request) {
        UserAccountResponse changed = userAccountService.changeStatus(employeeId, request);
        return ResponseEntity.ok(ApiResponse.success(changed));
    }
}
