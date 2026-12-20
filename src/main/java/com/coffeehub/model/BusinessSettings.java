package com.coffeehub.model;

import com.coffeehub.enumeration.TaxMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The café company. The table holds exactly one row, {@code id = 1}, created by the migration. */
@Entity
@Table(name = "business_settings")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BusinessSettings extends AuditableEntity {

    /** The only valid id (CHECK constraint ck_business_settings_single_row). */
    public static final short SINGLE_ROW_ID = 1;

    @Id
    @Setter(AccessLevel.NONE)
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

    // CHAR(3) in the database: without the JDBC type Hibernate would expect VARCHAR and fail validation.
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "base_currency", nullable = false, length = 3)
    private String baseCurrency;

    @Enumerated(EnumType.STRING)
    @Column(name = "tax_mode", nullable = false, length = 10)
    private TaxMode taxMode;

    @Column(name = "default_tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal defaultTaxRate;

    @Column(name = "khr_rounding", nullable = false)
    private int khrRounding;

    @Column(name = "default_language", nullable = false, length = 5)
    private String defaultLanguage;

    @Column(name = "receipt_header", length = 255)
    private String receiptHeader;

    @Column(name = "receipt_footer", length = 255)
    private String receiptFooter;
}
