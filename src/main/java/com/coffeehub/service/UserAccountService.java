package com.coffeehub.service;

import com.coffeehub.dto.UserAccountResponse;
import com.coffeehub.dto.UserAccountSummary;
import com.coffeehub.vo.useraccount.AccountStatusRequest;
import com.coffeehub.vo.useraccount.CreateUserAccountRequest;
import com.coffeehub.vo.useraccount.ResetPasswordRequest;
import java.util.List;

/** The login of one employee; every method but {@link #findOptions} takes the employee id (contract Phase 5). */
public interface UserAccountService {

    /** The logins that can get extra permissions: enabled, active employee, and not ADMIN or OWNER. */
    List<UserAccountSummary> findOptions();

    UserAccountResponse findByEmployeeId(Long employeeId);

    UserAccountResponse create(Long employeeId, CreateUserAccountRequest request);

    void resetPassword(Long employeeId, ResetPasswordRequest request);

    UserAccountResponse changeStatus(Long employeeId, AccountStatusRequest request);
}
