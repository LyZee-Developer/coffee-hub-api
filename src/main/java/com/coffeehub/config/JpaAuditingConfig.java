package com.coffeehub.config;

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
 * injected Clock. created_by / updated_by stay null while sign-in security is paused (owner's choice 2026-12-20):
 * there is no signed-in user to read; they get the username again when the session comes back. {@code modifyOnCreate = false} keeps updated_* empty on insert, as the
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

    /** Empty for now, so created_by / updated_by stay null (no signed-in user while security is paused). */
    @Bean
    public AuditorAware<String> auditorProvider() {
        return Optional::empty;
    }
}
