package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.EmployeeService;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.vo.employee.EmployeeRequest;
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

/** Owner only. The business always comes from the session, never from the request. */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.EMPLOYEES)
//@PreAuthorize("hasRole('OWNER')")
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public PageResponse<EmployeeResponse> index(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid EmployeeRequestFilter filter) {
        return employeeService.findAll(user, filter);
    }

    @GetMapping("/{id}")
    public EmployeeResponse getOne(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return employeeService.findById(user, id);
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody EmployeeRequest.Create request) {
        EmployeeResponse created = employeeService.create(user, request);
        return ResponseEntity.created(URI.create(ApiUrlConstant.EMPLOYEES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest.Update request) {
        return employeeService.update(user, id, request);
    }

    @PatchMapping("/{id}/status")
    public EmployeeResponse changeStatus(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest.ChangeStatus request) {
        return employeeService.changeStatus(user, id, request);
    }

    @PatchMapping("/{id}/login-status")
    public EmployeeResponse changeLoginStatus(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id, @Valid @RequestBody EmployeeRequest.ChangeLoginStatus request) {
        return employeeService.changeLoginStatus(user, id, request);
    }

    @PostMapping("/{id}/password-reset")
    public EmployeeResponse resetPassword(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest.PasswordReset request) {
        return employeeService.resetPassword(user, id, request);
    }

    @PostMapping("/{id}/unlock")
    public EmployeeResponse unlock(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return employeeService.unlock(user, id);
    }
}
