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
import com.coffeehub.exception.BranchNotAllowedException;
import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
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
    private final SessionTokenService tokenService;
    private final AuthProperties properties;
    private final Clock clock;

    /** Compared against when the username is unknown, so that case costs the same BCrypt work. */
    private final String dummyHash;

    public AuthServiceImpl(UserAccountRepository userAccountRepository, BranchRepository branchRepository,
            BusinessSettingsRepository businessSettingsRepository, PasswordEncoder passwordEncoder, SessionTokenService tokenService, AuthProperties properties,
            Clock clock) {
        this.userAccountRepository = userAccountRepository;
        this.branchRepository = branchRepository;
        this.businessSettingsRepository = businessSettingsRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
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
    public IssuedSession login(LoginRequest request) {
        Instant now = Instant.now(clock);
        // Entity columns are LocalDateTime in UTC; the JWT and the API keep the Instant.
        LocalDateTime nowUtc = DateUtils.toUtcLocalDateTime(now);
        UserAccount account = userAccountRepository.findForLogin(request.username()).orElse(null);
        if (account == null) {
            matches(request.password(), dummyHash);
            throw new InvalidCredentialsException();
        }

        boolean passwordMatches = matches(request.password(), account.getPasswordHash());
        boolean locked = isLocked(account, nowUtc);
        if (!passwordMatches) {
            if (!locked) {
                registerFailedAttempt(account, nowUtc);
            }
            throw new InvalidCredentialsException();
        }
        if (locked) {
            throw new AccountLockedException(DateUtils.toUtcInstant(account.getLockedUntil()));
        }
        Employee employee = account.getEmployee();
        if (!account.isEnabled() || !employee.isActive()) {
            throw new AccountDisabledException();
        }

        userAccountRepository.recordSuccessfulLogin(account.getId(), nowUtc);

        EmployeeSummary employeeSummary = EmployeeSummary.from(account);
        List<BranchSummary> branches = allowedBranches(employee.getId(), employeeSummary.getRole().getCode());
        // One branch only: choose it for the employee. More than one: the employee picks (contract 3).
        BranchSummary currentBranch = branches.size() == 1 ? branches.get(0) : null;
        Instant expiresAt = now.plus(properties.sessionDuration());
        String token = tokenService.issue(account.getId(), employee.getId(), employeeSummary.getRole().getCode(),
                currentBranch == null ? null : currentBranch.getId(), now, expiresAt);
        SessionResponse session = new SessionResponse(employeeSummary, loadBusiness(), branches, currentBranch);
        return new IssuedSession(session, token, expiresAt);
    }

    @Override
    public SessionResponse currentSession(AuthenticatedUser user) {
        List<BranchSummary> branches = allowedBranches(user.employeeId(), user.roleCode());
        BranchSummary currentBranch = user.branchId() == null ? null : findBranch(branches, user.branchId());
        return new SessionResponse(user.employee(), loadBusiness(), branches, currentBranch);
    }

    @Override
    public IssuedSession switchBranch(AuthenticatedUser user, Long branchId) {
        List<BranchSummary> branches = allowedBranches(user.employeeId(), user.roleCode());
        BranchSummary chosen = findBranch(branches, branchId);
        if (chosen == null) {
            throw new BranchNotAllowedException();
        }
        Instant now = Instant.now(clock);
        // Same exp as the current token: switching branches never extends the session.
        String token = tokenService.issue(user.accountId(), user.employeeId(), user.roleCode(), chosen.getId(), now,
                user.tokenExpiresAt());
        SessionResponse session = new SessionResponse(user.employee(), loadBusiness(), branches, chosen);
        return new IssuedSession(session, token, user.tokenExpiresAt());
    }

    /** The company name from business_settings row 1, or null while the owner has not saved the settings yet. */
    private BusinessSummary loadBusiness() {
        return businessSettingsRepository.findById(BusinessSettings.SINGLE_ROW_ID)
                .map(BusinessSummary::from)
                .orElse(null);
    }

    /** OWNER: every active branch. Others: only the active branches assigned in employee_branches. */
    private List<BranchSummary> allowedBranches(Long employeeId, String roleCode) {
        return RoleConstant.OWNER.equalsIgnoreCase(roleCode)
                ? branchRepository.findAllActive()
                : branchRepository.findActiveAssignedTo(employeeId);
    }

    private static BranchSummary findBranch(List<BranchSummary> branches, Long branchId) {
        return branches.stream().filter(branch -> branch.getId().equals(branchId)).findFirst().orElse(null);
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
