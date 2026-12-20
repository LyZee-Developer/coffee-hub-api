package com.coffeehub.constant;

import com.coffeehub.enumeration.BranchCurrency;

/** Messages, defaults and database names for the branch feature (api-contract 4). */
public interface BranchConstant {
    String DEFAULT_TIMEZONE = "Asia/Phnom_Penh";
    BranchCurrency DEFAULT_CURRENCY = BranchCurrency.USD;

    String CODE_REGEX = "^[A-Za-z0-9-]+$";
    String CURRENCY_REGEX = "^(USD|KHR)$";
    String SORT_REGEX = "^(name|code|city|createdAt)(,(asc|desc))?$";

    String CODE_REQUIRED = "Enter the branch code.";
    String CODE_TOO_LONG = "The code can have at most 20 characters.";
    String CODE_INVALID = "Use only letters, digits and - in the code.";
    String NAME_REQUIRED = "Enter the branch name.";
    String NAME_TOO_LONG = "The name can have at most 150 characters.";
    String PHONE_TOO_LONG = "The phone number can have at most 32 characters.";
    String ADDRESS_TOO_LONG = "The address can have at most 255 characters.";
    String CITY_TOO_LONG = "The city can have at most 100 characters.";
    String TIMEZONE_INVALID = "Choose a valid time zone, for example Asia/Phnom_Penh.";
    String CURRENCY_INVALID = "Choose USD or KHR.";
    String TAX_RATE_RANGE = "The tax rate must be between 0 and 100.";
    String TAX_RATE_DIGITS = "The tax rate can have at most 2 decimals.";
    String LATITUDE_RANGE = "The latitude must be between -90 and 90.";
    String LATITUDE_DIGITS = "The latitude can have at most 6 decimals.";
    String LONGITUDE_RANGE = "The longitude must be between -180 and 180.";
    String LONGITUDE_DIGITS = "The longitude can have at most 6 decimals.";
    String LATITUDE_MISSING = "Enter the latitude too, or clear the longitude.";
    String LONGITUDE_MISSING = "Enter the longitude too, or clear the latitude.";
    String RECEIPT_FOOTER_TOO_LONG = "The receipt footer can have at most 255 characters.";
    String ACTIVE_REQUIRED = "Choose active or inactive.";

    String SEARCH_TOO_LONG = "The search text can have at most 100 characters.";
    String PAGE_INVALID = "The page must be 0 or more.";
    String SIZE_INVALID = "The size must be between 1 and 100.";
    String SORT_INVALID = "Sort by name, code, city or createdAt, then ,asc or ,desc.";

    String CODE_TAKEN = "Another branch of your business already uses this code.";
    String NAME_TAKEN = "Another branch of your business already uses this name.";
    String LAST_ACTIVE_BRANCH = "The last active branch cannot be deactivated.";

    /** Names of the unique indexes on lower(code) / lower(name) (db-design 3.2). Used to recognise a race. */
    String CODE_UNIQUE_INDEX = "uk_branches_business_code_lower";
    String NAME_UNIQUE_INDEX = "uk_branches_business_name_lower";
}
