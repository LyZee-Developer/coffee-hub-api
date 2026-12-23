package com.coffeehub.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code coffeehub.auth.*}: the sign-in lock rules.
 *
 * @param maxFailedAttempts consecutive wrong passwords that lock the account
 * @param lockDuration      how long the account stays locked
 */
@ConfigurationProperties(prefix = "coffeehub.auth")
public record AuthProperties(
        @DefaultValue("5") int maxFailedAttempts,
        @DefaultValue("15m") Duration lockDuration) {
}
