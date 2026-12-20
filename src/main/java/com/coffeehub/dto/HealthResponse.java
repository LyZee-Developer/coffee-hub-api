package com.coffeehub.dto;

import com.coffeehub.enumeration.ComponentStatus;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HealthResponse {

    private ComponentStatus status;
    private ComponentStatus database;
    private Instant timestamp;
}
