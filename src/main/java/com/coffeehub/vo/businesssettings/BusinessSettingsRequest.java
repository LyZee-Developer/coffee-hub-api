package com.coffeehub.vo.businesssettings;

import com.coffeehub.constant.BusinessSettingsConstant;
import com.coffeehub.enumeration.TaxMode;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor
public class BusinessSettingsRequest {

    @NotBlank(message = BusinessSettingsConstant.NAME_REQUIRED)
    @Size(max = 150, message = BusinessSettingsConstant.TOO_LONG)
    private String name;

    @Size(max = 150, message = BusinessSettingsConstant.TOO_LONG)
    private String nameEn;

    @Size(max = 200, message = BusinessSettingsConstant.TOO_LONG)
    private String legalName;

    @Size(max = 50, message = BusinessSettingsConstant.TOO_LONG)
    private String taxNumber;

    @Size(max = 32, message = BusinessSettingsConstant.TOO_LONG)
    @Pattern(regexp = BusinessSettingsConstant.PHONE_REGEX, message = BusinessSettingsConstant.PHONE_INVALID)
    private String phone;

    @Size(max = 255, message = BusinessSettingsConstant.TOO_LONG)
    private String address;

    @Size(max = 500, message = BusinessSettingsConstant.TOO_LONG)
    @Pattern(regexp = BusinessSettingsConstant.LOGO_URL_REGEX, message = BusinessSettingsConstant.LOGO_URL_INVALID)
    private String logoUrl;

    @NotNull(message = BusinessSettingsConstant.CURRENCY_INVALID)
    @Pattern(regexp = BusinessSettingsConstant.CURRENCY_REGEX, message = BusinessSettingsConstant.CURRENCY_INVALID)
    private String baseCurrency;

    @Setter
    @NotNull(message = BusinessSettingsConstant.TAX_MODE_REQUIRED)
    private TaxMode taxMode;

    @Setter
    @NotNull(message = BusinessSettingsConstant.TAX_RATE_REQUIRED)
    @DecimalMin(value = "0.00", message = BusinessSettingsConstant.TAX_RATE_RANGE)
    @DecimalMax(value = "100.00", message = BusinessSettingsConstant.TAX_RATE_RANGE)
    @Digits(integer = 3, fraction = 2, message = BusinessSettingsConstant.TAX_RATE_DECIMALS)
    private BigDecimal defaultTaxRate;

    @Setter
    @NotNull(message = BusinessSettingsConstant.KHR_ROUNDING_REQUIRED)
    @KhrRounding
    private Integer khrRounding;

    @NotNull(message = BusinessSettingsConstant.LANGUAGE_INVALID)
    @Pattern(regexp = BusinessSettingsConstant.LANGUAGE_REGEX, message = BusinessSettingsConstant.LANGUAGE_INVALID)
    private String defaultLanguage;

    @Size(max = 255, message = BusinessSettingsConstant.TOO_LONG)
    private String receiptHeader;

    @Size(max = 255, message = BusinessSettingsConstant.TOO_LONG)
    private String receiptFooter;

    // --- Text setters: trim, and turn empty text into null (see the class comment) ---------------

    public void setName(String name) {
        this.name = StringUtils.stripToNull(name);
    }

    public void setNameEn(String nameEn) {
        this.nameEn = StringUtils.stripToNull(nameEn);
    }

    public void setLegalName(String legalName) {
        this.legalName = StringUtils.stripToNull(legalName);
    }

    public void setTaxNumber(String taxNumber) {
        this.taxNumber = StringUtils.stripToNull(taxNumber);
    }

    public void setPhone(String phone) {
        this.phone = StringUtils.stripToNull(phone);
    }

    public void setAddress(String address) {
        this.address = StringUtils.stripToNull(address);
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = StringUtils.stripToNull(logoUrl);
    }

    public void setBaseCurrency(String baseCurrency) {
        this.baseCurrency = StringUtils.stripToNull(baseCurrency);
    }

    public void setDefaultLanguage(String defaultLanguage) {
        this.defaultLanguage = StringUtils.stripToNull(defaultLanguage);
    }

    public void setReceiptHeader(String receiptHeader) {
        this.receiptHeader = StringUtils.stripToNull(receiptHeader);
    }

    public void setReceiptFooter(String receiptFooter) {
        this.receiptFooter = StringUtils.stripToNull(receiptFooter);
    }
}
