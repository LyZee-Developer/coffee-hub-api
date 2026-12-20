package com.coffeehub.security;

import com.coffeehub.dto.EmployeeSummary;
import java.time.Instant;

/**
 * The signed-in user, rebuilt from the database on every request (never trusted from the token alone).
 * Carries the {@link EmployeeSummary} that {@code /me} returns, so it does not reload the employee.
 *
 * @param branchId         the branch claim of the token, or null when none was chosen (not yet checked against the
 *                         employee's current branches)
 * @param tokenExpiresAt   the token's {@code exp}; kept when the branch is switched
 */
public record AuthenticatedUser(
        long accountId,
        EmployeeSummary employee,
        Long branchId,
        Instant tokenExpiresAt) {

    public long employeeId() {
        return employee.getId();
    }

    /** The {@code roles.code} of the employee, e.g. "OWNER". */
    public String roleCode() {
        return employee.getRole().getCode();
    }

    @Override
    public String toString() {
        return "AuthenticatedUser[accountId=" + accountId + "]"; // no personal data in logs
    }
}
