package com.coffeehub.dto;

import com.coffeehub.model.UserAccount;
import com.coffeehub.util.DateUtils;
import java.time.Instant;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Contract 5 "UserAccountResponse". The password hash is never part of it. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserAccountResponse {

    private Long id;
    private Long employeeId;
    private String username;
    private boolean enabled;
    private boolean locked;
    private Instant lockedUntil;
    private int failedLoginAttempts;
    private Instant lastLoginAt;
    private Instant passwordChangedAt;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    /** @param now the current UTC time, to tell whether the lock is still running */
    public static UserAccountResponse from(UserAccount account, LocalDateTime now) {
        boolean locked = account.getLockedUntil() != null && now.isBefore(account.getLockedUntil());
        return new UserAccountResponse(
                account.getId(),
                account.getEmployee().getId(),
                account.getUsername(),
                account.isEnabled(),
                locked,
                DateUtils.toUtcInstant(account.getLockedUntil()),
                account.getFailedLoginAttempts(),
                DateUtils.toUtcInstant(account.getLastLoginAt()),
                DateUtils.toUtcInstant(account.getPasswordChangedAt()),
                DateUtils.toUtcInstant(account.getCreatedAt()),
                account.getCreatedBy(),
                DateUtils.toUtcInstant(account.getUpdatedAt()),
                account.getUpdatedBy());
    }
}
