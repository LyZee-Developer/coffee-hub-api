package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "branches")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Branch extends AuditableEntity {

    public static final String DEFAULT_TIMEZONE = "Asia/Phnom_Penh";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    // The unique indexes are on lower(code) and lower(name); do not add unique = true here.
    @Column(name = "code", nullable = false, length = 20)
    private String code;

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

    // Hibernate inserts every column, so the Java defaults must equal the database defaults.
    @Column(name = "timezone", nullable = false, length = 50)
    private String timezone = DEFAULT_TIMEZONE;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Branch(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
