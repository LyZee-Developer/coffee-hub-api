package com.coffeehub.dto;

import com.coffeehub.model.BusinessSettings;

/** The one company of this installation (no id), from business_settings row 1. */
public record BusinessSummary(String name, String nameEn) {

    public static BusinessSummary from(BusinessSettings settings) {
        return new BusinessSummary(settings.getName(), settings.getNameEn());
    }
}
