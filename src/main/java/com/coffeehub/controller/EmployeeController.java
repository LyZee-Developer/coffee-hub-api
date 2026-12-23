package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.service.EmployeeService;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.util.PaginationUtils;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.employee.EmployeeRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.EMPLOYEES)
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<EmployeeResponse>>> index(EmployeeRequestFilter filter,
            @PageableDefault(size = PaginationUtils.DEFAULT_SIZE, sort = EmployeeConstant.DEFAULT_SORT) Pageable pageable) {
        PageResponse<EmployeeResponse> employees = employeeService.findAll(filter, pageable);
        return ResponseEntity.ok(ApiResponse.success(employees));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EmployeeResponse>> create(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = employeeService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EmployeeResponse>> update(@PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse updated = employeeService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<EmployeeResponse>> changeStatus(@PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {
        EmployeeResponse changed = employeeService.changeStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(changed));
    }
}
