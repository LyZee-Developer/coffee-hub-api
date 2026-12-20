package com.coffeehub.service;

import com.coffeehub.dto.SessionResponse;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.vo.auth.ChangePasswordRequest;
import com.coffeehub.vo.auth.LoginRequest;
import java.time.Instant;

public interface AuthService {

    /** The response body plus the token to put in the cookie. The token never goes into a body. */
    record IssuedSession(SessionResponse session, String token, Instant expiresAt) {

        @Override
        public String toString() {
            return "IssuedSession[expiresAt=" + expiresAt + "]";
        }
    }

    IssuedSession login(LoginRequest request);

    SessionResponse currentSession(AuthenticatedUser user);

    IssuedSession switchBranch(AuthenticatedUser user, Long branchId);

    /**
     * Sets the signed-in user's own password (contract Feature 2, section 2). A wrong current password counts as a
     * failed sign-in attempt; reaching the lock throws {@code AccountLockedException}. Returns a fresh token with
     * the same expiry as the current one.
     */
    IssuedSession changePassword(AuthenticatedUser user, ChangePasswordRequest request);
}
