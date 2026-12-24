package com.coffeehub.service.impl.auth;

import com.coffeehub.config.AuthProperties;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.BusinessSummary;
import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.exception.AccountDisabledException;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.exception.ApiException;
import com.coffeehub.exception.InvalidCredentialsException;
import com.coffeehub.model.UserAccount;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.service.AuthService;
import com.coffeehub.util.DateUtils;
import com.coffeehub.vo.auth.LoginRequest;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@Slf4j
public class AuthServiceImpl implements AuthService {

    private static final int MAX_BCRYPT_BYTES = 72;

    private final UserAccountRepository userAccountRepository;
    private final BranchRepository branchRepository;
    private final BusinessSettingsRepository businessSettingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties properties;
    private final Clock clock;

    /** Compared against when the username is unknown, so that case costs the same BCrypt work. */
    private final String dummyHash;

    public AuthServiceImpl(UserAccountRepository userAccountRepository, BranchRepository branchRepository,
            BusinessSettingsRepository businessSettingsRepository, PasswordEncoder passwordEncoder, AuthProperties properties,
            Clock clock) {
        this.userAccountRepository = userAccountRepository;
        this.branchRepository = branchRepository;
        this.businessSettingsRepository = businessSettingsRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Business-rule failures must not roll back: the failed-attempt counter and the lock are written in the same
     * transaction that then throws.
     */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public SessionResponse login(LoginRequest request) {
        LocalDateTime now = DateUtils.toUtcLocalDateTime(Instant.now(clock));
        UserAccount account = findAccountWithRightPassword(request, now);
        checkAccountCanSignIn(account, now);
        userAccountRepository.recordSuccessfulLogin(account.getId(), now);
        return buildSession(account);
    }

    private UserAccount findAccountWithRightPassword(LoginRequest request, LocalDateTime now) {
        UserAccount account = userAccountRepository.findForLogin(request.getUsername()).orElse(null);
        if (account == null) {
            matches(request.getPassword(), dummyHash); // same BCrypt work as a real check
            throw new InvalidCredentialsException();
        }
        if (!matches(request.getPassword(), account.getPasswordHash())) {
            if (!isLocked(account, now)) {
                registerFailedAttempt(account, now);
            }
            throw new InvalidCredentialsException();
        }
        return account;
    }

    /** Right password, but the account is locked, disabled, or the employee no longer works here. */
    private void checkAccountCanSignIn(UserAccount account, LocalDateTime now) {
        if (isLocked(account, now)) {
            throw new AccountLockedException(DateUtils.toUtcInstant(account.getLockedUntil()));
        }
        if (!account.isEnabled() || !account.getEmployee().isActive()) {
            throw new AccountDisabledException();
        }
    }

    /** Who signed in, the café, and the branches they may use. One branch only: it is chosen for them. */
    private SessionResponse buildSession(UserAccount account) {
        EmployeeSummary employee = EmployeeSummary.from(account);
        List<BranchSummary> branches = allowedBranches(employee.getId(), account.getEmployee().getRoleCode());
        BranchSummary currentBranch = branches.size() == 1 ? branches.get(0) : null;
        return new SessionResponse(employee, loadBusiness(), branches, currentBranch);
    }

    /** The company name from business_settings row 1, or null while the owner has not saved the settings yet. */
    private BusinessSummary loadBusiness() {
        return businessSettingsRepository.findById(BusinessSettings.SINGLE_ROW_ID)
                .map(BusinessSummary::from)
                .orElse(null);
    }

    /** OWNER: every active branch. Others, also without a role: only the active branches assigned in employee_branches. */
    private List<BranchSummary> allowedBranches(Long employeeId, String roleCode) {
        return RoleConstant.OWNER.equalsIgnoreCase(roleCode)
                ? branchRepository.findAllActive()
                : branchRepository.findActiveAssignedTo(employeeId);
    }

    /**
     * BCrypt only handles 72 bytes and Spring refuses longer input, but a longer password can never be right:
     * answer "no" (after the same BCrypt work) instead of failing with a 500.
     */
    private boolean matches(String rawPassword, String hash) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
            passwordEncoder.matches("", dummyHash);
            return false;
        }
        return passwordEncoder.matches(rawPassword, hash);
    }

    private static boolean isLocked(UserAccount account, LocalDateTime now) {
        return account.getLockedUntil() != null && now.isBefore(account.getLockedUntil());
    }

    /**
     * Counts a wrong password; the Nth in a row locks the account and restarts the counter. Attempts during a lock
     * (also one that a concurrent request just set) are neither counted nor extend the lock.
     */
    private void registerFailedAttempt(UserAccount account, LocalDateTime now) {
        int counted = userAccountRepository.incrementFailedAttempts(account.getId(), now);
        if (counted == 0) {
            return;
        }
        if (userAccountRepository.findFailedAttempts(account.getId()) >= properties.maxFailedAttempts()) {
            LocalDateTime lockedUntil = now.plus(properties.lockDuration());
            userAccountRepository.lock(account.getId(), lockedUntil, now);
            log.warn("Account {} locked until {} after repeated failed sign-ins", account.getId(), lockedUntil);
        }
    }
}
