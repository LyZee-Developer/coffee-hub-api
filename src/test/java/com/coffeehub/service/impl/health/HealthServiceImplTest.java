package com.coffeehub.service.impl.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.coffeehub.dto.HealthResponse;
import com.coffeehub.enumeration.ComponentStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

class HealthServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-12T08:30:00Z");

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final HealthServiceImpl service = new HealthServiceImpl(jdbcTemplate, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void reportsUpWhenDatabaseAnswers() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class))).thenReturn(1);

        assertThat(service.check()).usingRecursiveComparison().isEqualTo(new HealthResponse(ComponentStatus.UP, ComponentStatus.UP, NOW));
    }

    @Test
    void reportsDownWhenDatabaseIsUnreachable() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class)))
                .thenThrow(new DataAccessResourceFailureException("connection refused"));

        assertThat(service.check()).usingRecursiveComparison().isEqualTo(new HealthResponse(ComponentStatus.DOWN, ComponentStatus.DOWN, NOW));
    }
}
