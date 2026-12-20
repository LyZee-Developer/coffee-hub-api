package com.coffeehub.vo.businesssettings;

import com.coffeehub.constant.BusinessSettingsConstant;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The value must be one of {@link BusinessSettingsConstant#ALLOWED_KHR_ROUNDINGS}. {@code null} is left to {@code @NotNull}. */
@Documented
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = KhrRounding.Validator.class)
public @interface KhrRounding {

    String message() default BusinessSettingsConstant.KHR_ROUNDING_INVALID;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<KhrRounding, Integer> {

        @Override
        public boolean isValid(Integer value, ConstraintValidatorContext context) {
            return value == null || BusinessSettingsConstant.ALLOWED_KHR_ROUNDINGS.contains(value);
        }
    }
}
