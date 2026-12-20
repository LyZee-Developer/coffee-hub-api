package com.coffeehub.config;

import com.coffeehub.util.SecurityUtils;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Fills created_at / created_by / updated_at / updated_by on entities (see {@code AuditableEntity}), using the
 * injected Clock and the signed-in user's username. {@code modifyOnCreate = false} keeps updated_* empty on insert, as the
 * database design says ("empty until the first update").
 */
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider", auditorAwareRef = "auditorProvider",
        modifyOnCreate = false)
public class JpaAuditingConfig {

    @Bean
    public DateTimeProvider auditingDateTimeProvider(Clock clock) {
        return () -> Optional.of(LocalDateTime.now(clock));
    }

    /** The signed-in user's username; empty (so the column stays null) when nobody is signed in, e.g. the dev seed. */
    @Bean
    public AuditorAware<String> auditorProvider() {
        return SecurityUtils::currentUsername;
    }
}
