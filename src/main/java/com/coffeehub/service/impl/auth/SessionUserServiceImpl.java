package com.coffeehub.service.impl.auth;

import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.SessionUserService;
import com.coffeehub.util.DateUtils;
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
                .map(account -> new AuthenticatedUser(account.getId(), EmployeeSummary.from(account), branchId,
                        expiresAt));
    }

    /** iat has second precision, so compare at that precision to avoid rejecting a token issued in the same second. */
    private static boolean issuedBeforePasswordChange(Instant issuedAt, UserAccount account) {
        Instant passwordChangedAt = DateUtils.toUtcInstant(account.getPasswordChangedAt());
        return issuedAt.isBefore(passwordChangedAt.truncatedTo(ChronoUnit.SECONDS));
    }
}
