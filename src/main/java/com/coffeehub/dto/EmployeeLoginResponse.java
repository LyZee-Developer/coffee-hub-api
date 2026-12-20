package com.coffeehub.dto;

import java.time.Instant;

public record EmployeeLoginResponse(boolean enabled, boolean locked, Instant lockedUntil,
                                    boolean passwordChangeRequired, Instant lastLoginAt) {
}
