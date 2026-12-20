package com.coffeehub.dto;

import com.coffeehub.enumeration.TaxMode;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.util.DateUtils;
import java.math.BigDecimal;
import java.time.Instant;

/** Contract 1.1. {@code createdBy} / {@code updatedBy} are the username of who saved it, or null when made by the installation. */
public record BusinessSettingsResponse(
        String name,
        String nameEn,
        String legalName,
        String taxNumber,
        String phone,
        String address,
        String logoUrl,
        String baseCurrency,
        TaxMode taxMode,
        BigDecimal defaultTaxRate,
        int khrRounding,
        String defaultLanguage,
        String receiptHeader,
        String receiptFooter,
        Instant createdAt,
        String createdBy,
        Instant updatedAt,
        String updatedBy) {

    public static BusinessSettingsResponse from(BusinessSettings settings) {
        return new BusinessSettingsResponse(
                settings.getName(),
                settings.getNameEn(),
                settings.getLegalName(),
                settings.getTaxNumber(),
                settings.getPhone(),
                settings.getAddress(),
                settings.getLogoUrl(),
                settings.getBaseCurrency(),
                settings.getTaxMode(),
                settings.getDefaultTaxRate(),
                settings.getKhrRounding(),
                settings.getDefaultLanguage(),
                settings.getReceiptHeader(),
                settings.getReceiptFooter(),
                DateUtils.toUtcInstant(settings.getCreatedAt()),
                settings.getCreatedBy(),
                DateUtils.toUtcInstant(settings.getUpdatedAt()),
                settings.getUpdatedBy());
    }
}
