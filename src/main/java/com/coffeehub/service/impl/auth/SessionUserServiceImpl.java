package com.coffeehub.service.impl.auth;

import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.SessionUserService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class SessionUserServiceImpl implements SessionUserService {

    private final UserAccountRepository userAccountRepository;

    @Override
    public Optional<AuthenticatedUser> loadActiveUser(long accountId, long employeeId, Long branchId, Instant issuedAt,
            Instant expiresAt) {
        return userAccountRepository.findForSession(accountId)
                .filter(account -> account.isEnabled() && account.getEmployee().isActive())
                .filter(account -> account.getEmployee().getId().equals(employeeId))
                .filter(account -> !issuedBeforePasswordChange(issuedAt, account))
                .map(account -> toPrincipal(account, branchId, expiresAt));
    }

    /** iat has second precision, so compare at that precision to avoid rejecting a token issued in the same second. */
    private static boolean issuedBeforePasswordChange(Instant issuedAt, UserAccount account) {
        return issuedAt.isBefore(account.getPasswordChangedAt().truncatedTo(ChronoUnit.SECONDS));
    }

    private static AuthenticatedUser toPrincipal(UserAccount account, Long branchId, Instant expiresAt) {
        Employee employee = account.getEmployee();
        return new AuthenticatedUser(
                account.getId(),
                employee.getId(),
                employee.getBusiness().getId(),
                employee.getBusiness().getName(),
                employee.getFullName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getRole(),
                branchId,
                expiresAt,
                account.isMustChangePassword());
    }
}
