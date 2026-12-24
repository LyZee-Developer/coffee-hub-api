package com.coffeehub.service.impl.useraccount;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.constant.UserAccountConstant;
import com.coffeehub.dto.UserAccountResponse;
import com.coffeehub.dto.UserAccountSummary;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.service.UserAccountService;
import com.coffeehub.util.DateUtils;
import com.coffeehub.vo.useraccount.AccountStatusRequest;
import com.coffeehub.vo.useraccount.CreateUserAccountRequest;
import com.coffeehub.vo.useraccount.ResetPasswordRequest;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAccountServiceImpl implements UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Override
    public List<UserAccountSummary> findOptions() {
        return userAccountRepository.findOptions(RoleConstant.WITH_ALL_PERMISSIONS).stream()
                .map(UserAccountSummary::from)
                .toList();
    }

    @Override
    public UserAccountResponse findByEmployeeId(Long employeeId) {
        return toResponse(getAccountOrThrow(employeeId));
    }

    @Override
    @Transactional
    public UserAccountResponse create(Long employeeId, CreateUserAccountRequest request) {
        Employee employee = employeeRepository.findById(employeeId).orElseThrow(ResourceNotFoundException::new);
        if (!employee.isActive()) {
            throw new ConflictException(ErrorCode.EMPLOYEE_INACTIVE, UserAccountConstant.EMPLOYEE_INACTIVE);
        }
        if (userAccountRepository.existsByEmployeeId(employeeId)) {
            throw new ConflictException(ErrorCode.USER_ACCOUNT_EXISTS, UserAccountConstant.USER_ACCOUNT_EXISTS);
        }
        checkPassword(request.getPassword(), request.getUsername(), "password");
        if (userAccountRepository.existsByUsernameIgnoringCase(request.getUsername())) {
            throw new ConflictException(ErrorCode.USERNAME_TAKEN, "username", UserAccountConstant.USERNAME_TAKEN);
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());
        UserAccount account = new UserAccount(employee, request.getUsername(), passwordHash, now());
        UserAccount saved = userAccountRepository.saveAndFlush(account);
        return toResponse(saved);
    }

    /** Also removes the lock and the wrong-password count, so the staff member can sign in at once (contract 5.4). */
    @Override
    @Transactional
    public void resetPassword(Long employeeId, ResetPasswordRequest request) {
        UserAccount account = getAccountOrThrow(employeeId);
        checkPassword(request.getNewPassword(), account.getUsername(), "newPassword");

        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        account.setPasswordChangedAt(now());
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);
        userAccountRepository.saveAndFlush(account);
    }

    @Override
    @Transactional
    public UserAccountResponse changeStatus(Long employeeId, AccountStatusRequest request) {
        UserAccount account = getAccountOrThrow(employeeId);
        account.setEnabled(request.getEnabled());
        UserAccount saved = userAccountRepository.saveAndFlush(account);
        return toResponse(saved);
    }

    /** An unknown employee and an employee without a login both answer 404. */
    private UserAccount getAccountOrThrow(Long employeeId) {
        return userAccountRepository.findByEmployeeId(employeeId).orElseThrow(ResourceNotFoundException::new);
    }

    /**
     * The password rules the request class cannot check alone: not the username (owner Q2), and at most 72 bytes,
     * because BCrypt ignores the rest and sign-in refuses longer passwords.
     */
    private static void checkPassword(String password, String username, String field) {
        if (password.getBytes(StandardCharsets.UTF_8).length > UserAccountConstant.PASSWORD_MAX_BYTES) {
            throw new ValidationFailedException(field, UserAccountConstant.PASSWORD_TOO_LONG);
        }
        if (password.equalsIgnoreCase(username)) {
            throw new ValidationFailedException(field, UserAccountConstant.PASSWORD_SAME_AS_USERNAME);
        }
    }

    private UserAccountResponse toResponse(UserAccount account) {
        return UserAccountResponse.from(account, now());
    }

    private LocalDateTime now() {
        return DateUtils.nowUtc(clock);
    }
}
