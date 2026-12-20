package com.coffeehub.constant;

import java.util.Set;

/** Rules and messages of the business settings request (api-contract-management.md, phase 1, section 1.2). */
public interface BusinessSettingsConstant {

    /** Same rule as the database check ck_business_settings_khr_rounding. */
    Set<Integer> ALLOWED_KHR_ROUNDINGS = Set.of(1, 100, 500, 1000);

    String CURRENCY_REGEX = "USD|KHR";
    String LANGUAGE_REGEX = "km|en";
    String PHONE_REGEX = "[0-9 +\\-]+";
    String LOGO_URL_REGEX = "https?://\\S+";

    /** {max} is filled in by Bean Validation from the {@code @Size} it belongs to. */
    String TOO_LONG = "Use at most {max} characters.";
    String NAME_REQUIRED = "Enter the business name.";
    String PHONE_INVALID = "Phone can only have digits, spaces, + and -.";
    String LOGO_URL_INVALID = "Logo address must start with http:// or https://.";
    String CURRENCY_INVALID = "Choose USD or KHR.";
    String TAX_MODE_REQUIRED = "Choose a tax mode.";
    String TAX_RATE_REQUIRED = "Enter the default tax rate.";
    String TAX_RATE_RANGE = "Tax rate must be between 0 and 100.";
    String TAX_RATE_DECIMALS = "Tax rate can have at most 2 decimals.";
    String KHR_ROUNDING_REQUIRED = "Choose the KHR rounding.";
    String KHR_ROUNDING_INVALID = "KHR rounding must be 1, 100, 500 or 1000.";
    String LANGUAGE_INVALID = "Choose km or en.";
}
