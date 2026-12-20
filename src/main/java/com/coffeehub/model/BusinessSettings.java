package com.coffeehub.model;

import com.coffeehub.enumeration.TaxMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The café company. The table holds exactly one row, {@code id = 1}, created from the UI (dev: DevDataSeeder). */
@Entity
@Table(name = "business_settings")
@Getter
@Setter
@NoArgsConstructor
public class BusinessSettings extends AuditableEntity {

    /** The only valid id; the service always saves the row with this id. */
    public static final short SINGLE_ROW_ID = 1;

    // Hibernate inserts every column, so the Java defaults must equal the @ColumnDefault values below.
    public static final String DEFAULT_BASE_CURRENCY = "USD";
    public static final TaxMode DEFAULT_TAX_MODE = TaxMode.EXCLUSIVE;
    public static final int DEFAULT_KHR_ROUNDING = 100;
    public static final String DEFAULT_LANGUAGE = "km";

    @Id
    @Column(name = "id")
    private Short id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "name_en", length = 150)
    private String nameEn;

    @Column(name = "legal_name", length = 200)
    private String legalName;

    @Column(name = "tax_number", length = 50)
    private String taxNumber;

    @Column(name = "phone", length = 32)
    private String phone;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "base_currency", nullable = false, length = 3, columnDefinition = "CHAR(3)")
    private String baseCurrency = DEFAULT_BASE_CURRENCY;

    @Enumerated(EnumType.STRING)
    @Column(name = "tax_mode", nullable = false, length = 10)
    private TaxMode taxMode = DEFAULT_TAX_MODE;

    @Column(name = "default_tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal defaultTaxRate = BigDecimal.ZERO;

    @Column(name = "khr_rounding", nullable = false)
    private int khrRounding = DEFAULT_KHR_ROUNDING;

    @Column(name = "default_language", nullable = false, length = 5)
    private String defaultLanguage = DEFAULT_LANGUAGE;

    @Column(name = "receipt_header", length = 255)
    private String receiptHeader;

    @Column(name = "receipt_footer", length = 255)
    private String receiptFooter;

    public BusinessSettings(String name) {
        this.id = SINGLE_ROW_ID;
        this.name = name;
    }
}
