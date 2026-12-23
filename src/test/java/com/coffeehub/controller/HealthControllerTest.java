package com.coffeehub.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.dto.HealthResponse;
import com.coffeehub.enumeration.ComponentStatus;
import com.coffeehub.service.HealthService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import(SecurityConfig.class)
class HealthControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-12T08:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @Test
    void returns200WhenDatabaseIsUp() throws Exception {
        when(healthService.check()).thenReturn(new HealthResponse(ComponentStatus.UP, ComponentStatus.UP, NOW));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("UP"))
                .andExpect(jsonPath("$.data.timestamp").value("2026-12-12T08:30:00Z"));
    }

    @Test
    void returns503WhenDatabaseIsDown() throws Exception {
        when(healthService.check()).thenReturn(new HealthResponse(ComponentStatus.DOWN, ComponentStatus.DOWN, NOW));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.data.status").value("DOWN"))
                .andExpect(jsonPath("$.data.database").value("DOWN"));
    }

    @Test
    void unknownPath_returns404NotAuthentication() throws Exception {
        // Sign-in security is paused (2026-12-20): nothing answers 401.
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isNotFound());
    }
}
