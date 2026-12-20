package com.coffeehub.service;

import com.coffeehub.security.AuthenticatedUser;
import java.time.Instant;
import java.util.Optional;

public interface SessionUserService {

    /**
     * Loads the account and employee behind a session token. Empty when the account no longer exists, is
     * disabled, the employee is inactive, the token does not belong to this account's employee, or the token
     * was issued before the last password change.
     */
    Optional<AuthenticatedUser> loadActiveUser(long accountId, long employeeId, Long branchId, Instant issuedAt,
            Instant expiresAt);
}
