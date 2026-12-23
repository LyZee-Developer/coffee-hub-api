package com.coffeehub.service;

import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.employee.EmployeeRequest;
import org.springframework.data.domain.Pageable;

public interface EmployeeService {

    PageResponse<EmployeeResponse> findAll(EmployeeRequestFilter filter, Pageable pageable);

    EmployeeResponse findById(Long id);

    EmployeeResponse create(EmployeeRequest request);

    EmployeeResponse update(Long id, EmployeeRequest request);

    EmployeeResponse changeStatus(Long id, StatusRequest request);
}
