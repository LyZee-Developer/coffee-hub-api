package com.coffeehub.service;

import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.vo.employee.EmployeeRequest;

/**
 * Employee and login-account management for the owner (Feature 2). Every method is limited to the business of
 * {@code actor}; an id of another business is reported as {@code ResourceNotFoundException}.
 */
public interface EmployeeService {

    PageResponse<EmployeeResponse> findAll(AuthenticatedUser actor, EmployeeRequestFilter filter);

    EmployeeResponse findById(AuthenticatedUser actor, Long id);

    EmployeeResponse create(AuthenticatedUser actor, EmployeeRequest.Create request);

    EmployeeResponse update(AuthenticatedUser actor, Long id, EmployeeRequest.Update request);

    EmployeeResponse changeStatus(AuthenticatedUser actor, Long id, EmployeeRequest.ChangeStatus request);

    EmployeeResponse changeLoginStatus(AuthenticatedUser actor, Long id, EmployeeRequest.ChangeLoginStatus request);

    EmployeeResponse resetPassword(AuthenticatedUser actor, Long id, EmployeeRequest.PasswordReset request);

    EmployeeResponse unlock(AuthenticatedUser actor, Long id);
}
