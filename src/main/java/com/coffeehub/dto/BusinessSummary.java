package com.coffeehub.dto;

import com.coffeehub.model.BusinessSettings;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The one company of this installation (no id), from business_settings row 1. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BusinessSummary {

    private String name;
    private String nameEn;

    public static BusinessSummary from(BusinessSettings settings) {
        return new BusinessSummary(settings.getName(), settings.getNameEn());
    }
}
