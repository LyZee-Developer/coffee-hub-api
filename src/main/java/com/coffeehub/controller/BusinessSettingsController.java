package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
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
    public ResponseEntity<ApiResponse<BusinessSettingsResponse>> get() {
        BusinessSettingsResponse settings = businessSettingsService.get();
        return ResponseEntity.ok(ApiResponse.success(settings));
    }

    /** Contract 1.2: the first save answers 201, later saves 200. */
    @PutMapping
    public ResponseEntity<ApiResponse<BusinessSettingsResponse>> save(
            @Valid @RequestBody BusinessSettingsRequest request) {
        boolean firstSave = !businessSettingsService.exists();
        BusinessSettingsResponse saved = businessSettingsService.save(request);
        if (firstSave) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(saved));
        }
        return ResponseEntity.ok(ApiResponse.success(saved));
    }
}
