package com.coffeehub.service.impl.auth;

import com.coffeehub.config.AuthProperties;
import com.coffeehub.constant.AuthConstant;
import com.coffeehub.dto.BusinessSummary;
import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.exception.AccountDisabledException;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.exception.ApiException;
import com.coffeehub.exception.InvalidCredentialsException;
import com.coffeehub.exception.InvalidCurrentPasswordException;
import com.coffeehub.exception.BranchNotAllowedException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
import com.coffeehub.service.AuthService;
import com.coffeehub.vo.auth.ChangePasswordRequest;
import com.coffeehub.vo.auth.LoginRequest;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.InsufficientAuthenticationException;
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
    private final PasswordEncoder passwordEncoder;
    private final SessionTokenService tokenService;
    private final AuthProperties properties;
    private final Clock clock;

    /** Compared against when the email is unknown, so that case costs the same BCrypt work. */
    private final String dummyHash;

    public AuthServiceImpl(UserAccountRepository userAccountRepository, BranchRepository branchRepository,
            PasswordEncoder passwordEncoder, SessionTokenService tokenService, AuthProperties properties,
            Clock clock) {
        this.userAccountRepository = userAccountRepository;
        this.branchRepository = branchRepository;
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
        UserAccount account = userAccountRepository.findForLogin(request.email().strip()).orElse(null);
        if (account == null) {
            matches(request.password(), dummyHash);
            throw new InvalidCredentialsException();
        }

        boolean passwordMatches = matches(request.password(), account.getPasswordHash());
        boolean locked = isLocked(account, now);
        if (!passwordMatches) {
            if (!locked) {
                registerFailedAttempt(account, now);
            }
            throw new InvalidCredentialsException();
        }
        if (locked) {
            throw new AccountLockedException(account.getLockedUntil());
        }
        Employee employee = account.getEmployee();
        if (!account.isEnabled() || !employee.isActive()) {
            throw new AccountDisabledException();
        }

        userAccountRepository.recordSuccessfulLogin(account.getId(), now);

        List<BranchSummary> branches = allowedBranches(employee.getBusiness().getId(), employee.getId(), employee.getRole());
        BranchSummary currentBranch = branches.size() == 1 ? branches.get(0) : null;
        Instant expiresAt = now.plus(properties.sessionDuration());
        String token = tokenService.issue(account.getId(), employee.getId(),
                currentBranch == null ? null : currentBranch.id(), now, expiresAt);
        SessionResponse session = new SessionResponse(
                new EmployeeSummary(employee.getId(), employee.getFullName(), employee.getEmail(),
                        employee.getPhone(), employee.getRole()),
                new BusinessSummary(employee.getBusiness().getId(), employee.getBusiness().getName()),
                branches, currentBranch, account.isMustChangePassword());
        return new IssuedSession(session, token, expiresAt);
    }

    @Override
    public SessionResponse currentSession(AuthenticatedUser user) {
        List<BranchSummary> branches = allowedBranches(user.businessId(), user.employeeId(), user.role());
        BranchSummary currentBranch = user.branchId() == null ? null : findBranch(branches, user.branchId());
        return toResponse(user, branches, currentBranch);
    }

    @Override
    public IssuedSession switchBranch(AuthenticatedUser user, Long branchId) {
        List<BranchSummary> branches = allowedBranches(user.businessId(), user.employeeId(), user.role());
        BranchSummary chosen = findBranch(branches, branchId);
        if (chosen == null) {
            throw new BranchNotAllowedException();
        }
        Instant now = Instant.now(clock);
        // Same exp as the current token: switching branches never extends the session.
        String token = tokenService.issue(user.accountId(), user.employeeId(), chosen.id(), now,
                user.tokenExpiresAt());
        return new IssuedSession(toResponse(user, branches, chosen), token, user.tokenExpiresAt());
    }

    /**
     * Same transaction rules as login: the failed-attempt counter and the lock must survive the exception that
     * answers the request.
     */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public IssuedSession changePassword(AuthenticatedUser user, ChangePasswordRequest request) {
        if (request.newPassword().equals(request.currentPassword())) {
            throw new ValidationFailedException("newPassword", AuthConstant.NEW_PASSWORD_SAME);
        }
        Instant now = Instant.now(clock);
        UserAccount account = userAccountRepository.findForSession(user.accountId())
                .orElseThrow(() -> new InsufficientAuthenticationException("Invalid session."));
        if (isLocked(account, now)) {
            throw new AccountLockedException(account.getLockedUntil());
        }
        if (!matches(request.currentPassword(), account.getPasswordHash())) {
            Instant lockedUntil = registerFailedAttempt(account, now);
            if (lockedUntil != null) {
                throw new AccountLockedException(lockedUntil);
            }
            throw new InvalidCurrentPasswordException();
        }

        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        account.setPasswordChangedAt(now); // ends every other session of this account
        account.setMustChangePassword(false);
        account.setFailedLoginAttempts(0);
        log.info("Employee {} changed their own password", user.employeeId());

        List<BranchSummary> branches = allowedBranches(user.businessId(), user.employeeId(), user.role());
        BranchSummary currentBranch = user.branchId() == null ? null : findBranch(branches, user.branchId());
        // New token (iat = now, so it is not older than the password change) with the same exp as the current one.
        String token = tokenService.issue(user.accountId(), user.employeeId(),
                currentBranch == null ? null : currentBranch.id(), now, user.tokenExpiresAt());
        return new IssuedSession(toResponse(user, branches, currentBranch, false), token, user.tokenExpiresAt());
    }

    /** Owner: every active branch of the business. Others: their assigned active branches. Always one business. */
    private List<BranchSummary> allowedBranches(Long businessId, Long employeeId, EmployeeRole role) {
        return role == EmployeeRole.OWNER
                ? branchRepository.findActiveByBusiness(businessId)
                : branchRepository.findActiveAssigned(employeeId, businessId);
    }

    private static BranchSummary findBranch(List<BranchSummary> branches, Long branchId) {
        return branches.stream().filter(branch -> branch.id().equals(branchId)).findFirst().orElse(null);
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

    private static boolean isLocked(UserAccount account, Instant now) {
        return account.getLockedUntil() != null && now.isBefore(account.getLockedUntil());
    }

    /**
     * Counts a wrong password; the Nth in a row locks the account and restarts the counter.
     *
     * @return the end of the lock when the account is locked after this attempt (by it, or by a concurrent one),
     *         otherwise null
     */
    private Instant registerFailedAttempt(UserAccount account, Instant now) {
        int counted = userAccountRepository.incrementFailedAttempts(account.getId(), now);
        if (counted == 0) {
            // locked in the meantime by a concurrent attempt: neither counted nor extended
            Instant lockedUntil = userAccountRepository.findLockedUntil(account.getId());
            return lockedUntil != null && now.isBefore(lockedUntil) ? lockedUntil : null;
        }
        if (userAccountRepository.findFailedAttempts(account.getId()) >= properties.maxFailedAttempts()) {
            Instant lockedUntil = now.plus(properties.lockDuration());
            userAccountRepository.lock(account.getId(), lockedUntil, now);
            log.warn("Account {} locked until {} after repeated failed sign-ins", account.getId(), lockedUntil);
            return lockedUntil;
        }
        return null;
    }

    private static SessionResponse toResponse(AuthenticatedUser user, List<BranchSummary> branches,
            BranchSummary currentBranch) {
        return toResponse(user, branches, currentBranch, user.passwordChangeRequired());
    }

    private static SessionResponse toResponse(AuthenticatedUser user, List<BranchSummary> branches,
            BranchSummary currentBranch, boolean passwordChangeRequired) {
        return new SessionResponse(
                new EmployeeSummary(user.employeeId(), user.fullName(), user.email(), user.phone(), user.role()),
                new BusinessSummary(user.businessId(), user.businessName()),
                branches, currentBranch, passwordChangeRequired);
    }
}
