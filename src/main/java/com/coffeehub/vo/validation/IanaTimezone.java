package com.coffeehub.vo.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The text is an IANA time-zone id such as {@code Asia/Phnom_Penh}. Null is valid. */
@Documented
@Constraint(validatedBy = IanaTimezoneValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface IanaTimezone {

    String message() default "Choose a valid time zone.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
