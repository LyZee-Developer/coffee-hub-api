package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.HealthResponse;
import com.coffeehub.enumeration.ComponentStatus;
import com.coffeehub.service.HealthService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiUrlConstant.HEALTH)
@RequiredArgsConstructor
public class HealthController {

    private final HealthService healthService;

    /** 200 when everything is up; 503 (error shape, the details still in data) when the database is down. */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> health() {
        HealthResponse health = healthService.check();
        if (health.getStatus() == ComponentStatus.UP) {
            return ResponseEntity.ok(ApiResponse.success(health));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error(ErrorCode.SERVICE_UNAVAILABLE, "The service is not ready.", List.of(), health));
    }
}
