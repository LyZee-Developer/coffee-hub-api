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
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "employees",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_employees_employee_code", columnNames = "employee_code"),
                // A plain UNIQUE allows many NULLs, which is what "unique when not null" needs.
                @UniqueConstraint(name = "uk_employees_card_identity_no", columnNames = "card_identity_no")
        })
@Check(name = "ck_employees_gender", constraints = "gender IN ('MALE', 'FEMALE', 'OTHER')")
@Check(name = "ck_employees_end_date", constraints = "end_date IS NULL OR hire_date IS NULL OR end_date >= hire_date")
@Getter
@Setter
@NoArgsConstructor
public class Employee extends AuditableEntity {

    /** Employee ids and codes start at 1090 (owner's choice 2026-12-20): id 1090 → code EMP1090. */
    public static final int FIRST_ID = 1090;
    public static final String EMPLOYEE_CODE_PREFIX = "EMP";

    // A sequence (not IDENTITY) so the id is known as soon as the employee is saved; the code is built from it.
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "employees_id_seq")
    @SequenceGenerator(name = "employees_id_seq", sequenceName = "employees_id_seq",
            initialValue = FIRST_ID, allocationSize = 1)
    @Setter(AccessLevel.NONE)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false, foreignKey = @ForeignKey(name = "fk_employees_role"))
    @OnDelete(action = OnDeleteAction.RESTRICT)
    private Role role;

    // Filled by Hibernate on insert ("EMP" + id, see EmployeeCodeGenerator); never typed and never changed.
    @EmployeeCode
    @Column(name = "employee_code", nullable = false, length = 20, updatable = false)
    @Setter(AccessLevel.NONE)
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

    @ColumnDefault("true")
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Employee(Role role, String fullName, Gender gender) {
        this.role = role;
        this.fullName = fullName;
        this.gender = gender;
    }
}
