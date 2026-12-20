package com.coffeehub.model;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.enumeration.BranchCurrency;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "branches")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Branch extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "phone", length = 32)
    private String phone;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    // Hibernate inserts these field values, so the Java defaults must equal the database defaults (db-design 6.2).
    @Column(name = "timezone", nullable = false, length = 50)
    private String timezone = BranchConstant.DEFAULT_TIMEZONE;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false, length = 3)
    private BranchCurrency currency = BranchConstant.DEFAULT_CURRENCY;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "receipt_footer", length = 255)
    private String receiptFooter;

    @Column(name = "active", nullable = false)
    private boolean active;

    // Plain ids, not associations: the composite FK (business_id, created_by) is enforced by the database.
    // Null for rows created before Feature 3 or by the dev seeder.
    @Setter(AccessLevel.NONE)
    @Column(name = "created_by", updatable = false)
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    public Branch(Business business, String code, String name, boolean active) {
        this.business = business;
        this.code = code;
        this.name = name;
        this.active = active;
    }

    /** Sets who created the branch (and, as nobody edited it yet, who last updated it). Never from a request. */
    public void recordCreatedBy(Long employeeId) {
        this.createdBy = employeeId;
        this.updatedBy = employeeId;
    }
}
