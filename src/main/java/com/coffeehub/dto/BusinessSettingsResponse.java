package com.coffeehub.dto;

import com.coffeehub.enumeration.TaxMode;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.util.DateUtils;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Contract 1.1. {@code createdBy} / {@code updatedBy} are the username of who saved it, or null when made by the installation. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BusinessSettingsResponse {

    private String name;
    private String nameEn;
    private String legalName;
    private String taxNumber;
    private String phone;
    private String address;
    private String logoUrl;
    private String baseCurrency;
    private TaxMode taxMode;
    private BigDecimal defaultTaxRate;
    private int khrRounding;
    private String defaultLanguage;
    private String receiptHeader;
    private String receiptFooter;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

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
