package com.coffeehub.vo.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.ZoneId;
import java.util.Set;

public class IanaTimezoneValidator implements ConstraintValidator<IanaTimezone, String> {

    /** Region ids only ("Asia/Phnom_Penh", "UTC"): offsets such as "+03:00" are not IANA zones and are refused. */
    private static final Set<String> IANA_ZONE_IDS = ZoneId.getAvailableZoneIds();

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || IANA_ZONE_IDS.contains(value);
    }
}
