package com.coffeehub.dto;

import com.coffeehub.enumeration.ComponentStatus;
import java.time.Instant;

public record HealthResponse(ComponentStatus status, ComponentStatus database, Instant timestamp) {
}
