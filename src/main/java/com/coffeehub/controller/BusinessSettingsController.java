package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.BusinessSettingsResponse;
import com.coffeehub.service.BusinessSettingsService;
import com.coffeehub.vo.businesssettings.BusinessSettingsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.BUSINESS_SETTINGS)
public class BusinessSettingsController {

    private final BusinessSettingsService businessSettingsService;

    @GetMapping
    public BusinessSettingsResponse get() {
        return businessSettingsService.get();
    }

    @PutMapping
    public ResponseEntity<BusinessSettingsResponse> save(@Valid @RequestBody BusinessSettingsRequest request) {
        boolean firstSave = !businessSettingsService.exists();
        BusinessSettingsResponse saved = businessSettingsService.save(request);
        HttpStatus status = firstSave ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(saved);
    }
}
