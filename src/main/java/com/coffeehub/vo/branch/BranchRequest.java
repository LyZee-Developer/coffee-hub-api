package com.coffeehub.vo.branch;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.util.StringUtils;
import com.coffeehub.vo.validation.IanaTimezone;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of {@code POST} and {@code PUT /api/v1/branches} (contract 4.3, 4.4). Text is trimmed and an empty
 * optional text becomes {@code null}. Defaults for an omitted timezone / currency / taxRate are applied in the
 * service. The "latitude and longitude come together" rule is checked there too (it needs two fields).
 * Not accepted from the client: id, active, businessId, createdBy, updatedBy, timestamps (unknown fields are ignored).
 */
public record BranchRequest(
        @NotBlank(message = BranchConstant.CODE_REQUIRED)
        @Size(max = 20, message = BranchConstant.CODE_TOO_LONG)
        @Pattern(regexp = BranchConstant.CODE_REGEX, message = BranchConstant.CODE_INVALID) String code,
        @NotBlank(message = BranchConstant.NAME_REQUIRED)
        @Size(max = 150, message = BranchConstant.NAME_TOO_LONG) String name,
        @Size(max = 32, message = BranchConstant.PHONE_TOO_LONG) String phone,
        @Size(max = 255, message = BranchConstant.ADDRESS_TOO_LONG) String address,
        @Size(max = 100, message = BranchConstant.CITY_TOO_LONG) String city,
        @IanaTimezone(message = BranchConstant.TIMEZONE_INVALID) String timezone,
        @Pattern(regexp = BranchConstant.CURRENCY_REGEX, message = BranchConstant.CURRENCY_INVALID) String currency,
        @DecimalMin(value = "0", message = BranchConstant.TAX_RATE_RANGE)
        @DecimalMax(value = "100", message = BranchConstant.TAX_RATE_RANGE)
        @Digits(integer = 3, fraction = 2, message = BranchConstant.TAX_RATE_DIGITS) BigDecimal taxRate,
        @DecimalMin(value = "-90", message = BranchConstant.LATITUDE_RANGE)
        @DecimalMax(value = "90", message = BranchConstant.LATITUDE_RANGE)
        @Digits(integer = 2, fraction = 6, message = BranchConstant.LATITUDE_DIGITS) BigDecimal latitude,
        @DecimalMin(value = "-180", message = BranchConstant.LONGITUDE_RANGE)
        @DecimalMax(value = "180", message = BranchConstant.LONGITUDE_RANGE)
        @Digits(integer = 3, fraction = 6, message = BranchConstant.LONGITUDE_DIGITS) BigDecimal longitude,
        @Size(max = 255, message = BranchConstant.RECEIPT_FOOTER_TOO_LONG) String receiptFooter) {

    public BranchRequest {
        code = StringUtils.strip(code);
        name = StringUtils.strip(name);
        phone = StringUtils.stripToNull(phone);
        address = StringUtils.stripToNull(address);
        city = StringUtils.stripToNull(city);
        timezone = StringUtils.stripToNull(timezone);
        receiptFooter = StringUtils.stripToNull(receiptFooter);
    }
}
