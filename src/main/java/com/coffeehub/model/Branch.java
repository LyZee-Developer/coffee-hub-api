package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "branches", uniqueConstraints = {
        @UniqueConstraint(name = "uk_branches_code", columnNames = "code"),
        @UniqueConstraint(name = "uk_branches_name", columnNames = "name")
})
@Check(name = "ck_branches_code_format", constraints = "code ~ '^[A-Za-z0-9-]{1,20}$'")
@Getter
@Setter
@NoArgsConstructor
public class Branch extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    // Always stored in UPPER case (see setCode), so the plain unique constraint is case-insensitive in practice.
    @Setter(AccessLevel.NONE)
    @Column(name = "code", nullable = false, length = 20)
    private String code;

    // Khmer text cannot be case-normalised: the service must check for a duplicate name ignoring case.
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "name_en", length = 150)
    private String nameEn;

    @Column(name = "phone", length = 32)
    private String phone;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @ColumnDefault("true")
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Branch(String code, String name) {
        setCode(code);
        this.name = name;
    }

    public void setCode(String code) {
        this.code = code == null ? null : code.strip().toUpperCase(Locale.ROOT);
    }
}
