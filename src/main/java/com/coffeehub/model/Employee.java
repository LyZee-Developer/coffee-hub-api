package com.coffeehub.model;

import com.coffeehub.enumeration.Gender;
import com.coffeehub.model.generator.EmployeeCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
public class Employee extends AuditableEntity {

    public static final int FIRST_ID = 1090;
    public static final String EMPLOYEE_CODE_PREFIX = "EMP";

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "employees_id_seq")
    @SequenceGenerator(name = "employees_id_seq", sequenceName = "employees_id_seq",
            initialValue = FIRST_ID, allocationSize = 1)
    @Setter(AccessLevel.NONE)
    private Long id;

    // Null = no role yet; it can be given later (owner's choice 2026-12-24).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", foreignKey = @ForeignKey(name = "fk_employees_role"))
    private Role role;

    @EmployeeCode
    @Column(name = "employee_code", nullable = false, length = 20, updatable = false)
    private String employeeCode;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "full_name_en", length = 150)
    private String fullNameEn;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 10)
    private Gender gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "card_identity_no", length = 30)
    private String cardIdentityNo;

    @Column(name = "phone_1", length = 32)
    private String phone1;

    @Column(name = "phone_2", length = 32)
    private String phone2;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "job_title", length = 80)
    private String jobTitle;

    @Column(name = "hire_date")
    private LocalDate hireDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Employee(Role role, String fullName, Gender gender) {
        this.role = role;
        this.fullName = fullName;
        this.gender = gender;
    }

    /** Null when the employee has no role yet. */
    public String getRoleCode() {
        return role == null ? null : role.getCode();
    }
}
