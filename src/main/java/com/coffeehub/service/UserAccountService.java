package com.coffeehub.service;

import com.coffeehub.dto.UserAccountResponse;
import com.coffeehub.vo.useraccount.AccountStatusRequest;
import com.coffeehub.vo.useraccount.CreateUserAccountRequest;
import com.coffeehub.vo.useraccount.ResetPasswordRequest;

/** The login of one employee; every method takes the employee id (contract Phase 5). */
public interface UserAccountService {

    UserAccountResponse findByEmployeeId(Long employeeId);

    UserAccountResponse create(Long employeeId, CreateUserAccountRequest request);

    void resetPassword(Long employeeId, ResetPasswordRequest request);

    UserAccountResponse changeStatus(Long employeeId, AccountStatusRequest request);
}
