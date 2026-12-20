package com.coffeehub.security;

import com.coffeehub.enumeration.EmployeeRole;
import java.time.Instant;

/**
 * The signed-in user, rebuilt from the database on every request (never trusted from the token alone).
 * Carries what {@code /me} needs so it does not reload the employee.
 *
 * @param branchId           the branch claim of the token, or null when none was chosen (not yet checked against the
 *                         employee's current branches)
 * @param tokenExpiresAt   the token's {@code exp}; kept when the branch is switched
 * @param passwordChangeRequired the account still has a temporary password (feature 2: only a few calls are allowed)
 */
public record AuthenticatedUser(
        long accountId,
        long employeeId,
        long businessId,
        String businessName,
        String fullName,
        String email,
        String phone,
        EmployeeRole role,
        Long branchId,
        Instant tokenExpiresAt,
        boolean passwordChangeRequired) {

    @Override
    public String toString() {
        return "AuthenticatedUser[accountId=" + accountId + "]"; // no personal data in logs
    }
}
