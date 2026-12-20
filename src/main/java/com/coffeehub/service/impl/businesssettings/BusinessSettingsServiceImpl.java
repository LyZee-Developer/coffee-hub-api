package com.coffeehub.service.impl.businesssettings;

import com.coffeehub.dto.BusinessSettingsResponse;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.service.BusinessSettingsService;
import com.coffeehub.vo.businesssettings.BusinessSettingsRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BusinessSettingsServiceImpl implements BusinessSettingsService {

    private static final int TAX_RATE_SCALE = 2;

    private final BusinessSettingsRepository repository;

    @Override
    public BusinessSettingsResponse get() {
        BusinessSettings settings = repository.findById(BusinessSettings.SINGLE_ROW_ID)
                .orElseThrow(ResourceNotFoundException::new);
        return toResponse(settings);
    }

    @Override
    public boolean exists() {
        return repository.existsById(BusinessSettings.SINGLE_ROW_ID);
    }

    @Override
    @Transactional
    public BusinessSettingsResponse save(BusinessSettingsRequest request) {
        BusinessSettings settings = repository.findById(BusinessSettings.SINGLE_ROW_ID)
                .orElseGet(() -> new BusinessSettings(request.getName()));
        mapData(settings, request);
        BusinessSettings saved = repository.saveAndFlush(settings);
        return toResponse(saved);
    }

    private void mapData(BusinessSettings settings, BusinessSettingsRequest request) {
        settings.setName(request.getName());
        settings.setNameEn(request.getNameEn());
        settings.setLegalName(request.getLegalName());
        settings.setTaxNumber(request.getTaxNumber());
        settings.setPhone(request.getPhone());
        settings.setAddress(request.getAddress());
        settings.setLogoUrl(request.getLogoUrl());
        settings.setBaseCurrency(request.getBaseCurrency());
        settings.setTaxMode(request.getTaxMode());
        settings.setDefaultTaxRate(request.getDefaultTaxRate().setScale(TAX_RATE_SCALE));
        settings.setKhrRounding(request.getKhrRounding());
        settings.setDefaultLanguage(request.getDefaultLanguage());
        settings.setReceiptHeader(request.getReceiptHeader());
        settings.setReceiptFooter(request.getReceiptFooter());
    }

    private BusinessSettingsResponse toResponse(BusinessSettings settings) {
        return BusinessSettingsResponse.from(settings);
    }
}
