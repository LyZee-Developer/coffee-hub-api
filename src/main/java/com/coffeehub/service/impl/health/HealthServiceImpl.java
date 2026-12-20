package com.coffeehub.service.impl.health;

import com.coffeehub.dto.HealthResponse;
import com.coffeehub.enumeration.ComponentStatus;
import com.coffeehub.service.HealthService;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class HealthServiceImpl implements HealthService {

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    @Override
    public HealthResponse check() {
        ComponentStatus database = checkDatabase();
        return new HealthResponse(database, database, Instant.now(clock));
    }

    private ComponentStatus checkDatabase() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return Integer.valueOf(1).equals(result) ? ComponentStatus.UP : ComponentStatus.DOWN;
        } catch (DataAccessException ex) {
            return ComponentStatus.DOWN;
        }
    }
}
