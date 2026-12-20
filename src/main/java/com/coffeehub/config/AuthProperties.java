package com.coffeehub.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code coffeehub.auth.*}. The secret comes from the {@code JWT_SECRET} env var, never from a committed file.
 *
 * @param jwtSecret         base64 HS256 key, at least 32 bytes once decoded
 * @param cookieSecure      {@code false} only for local http development; null or empty means {@code true}
 * @param sessionDuration   fixed session length from sign-in
 * @param maxFailedAttempts consecutive wrong passwords that lock the account
 * @param lockDuration      how long the account stays locked
 */
@ConfigurationProperties(prefix = "coffeehub.auth")
public record AuthProperties(
        String jwtSecret,
        Boolean cookieSecure,
        @DefaultValue("12h") Duration sessionDuration,
        @DefaultValue("5") int maxFailedAttempts,
        @DefaultValue("15m") Duration lockDuration) {

    public boolean secureCookie() {
        return cookieSecure == null || cookieSecure;
    }

    @Override
    public String toString() {
        return "AuthProperties[sessionDuration=" + sessionDuration + ", maxFailedAttempts=" + maxFailedAttempts
                + ", lockDuration=" + lockDuration + "]"; // never print the secret
    }
}
