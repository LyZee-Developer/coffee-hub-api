package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** The login of one employee. It is created after the employee. Never print this object: it holds the hash. */
@Entity
@Table(name = "user_accounts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_accounts_employee", columnNames = "employee_id"),
        @UniqueConstraint(name = "uk_user_accounts_username", columnNames = "username")
})
@Check(name = "ck_user_accounts_username_format", constraints = "username ~ '^[A-Za-z0-9._-]{3,50}$'")
@Check(name = "ck_user_accounts_failed_login_attempts", constraints = "failed_login_attempts >= 0")
@Getter
@Setter
@NoArgsConstructor
public class UserAccount extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_accounts_employee"))
    @OnDelete(action = OnDeleteAction.RESTRICT)
    private Employee employee;

    // Always stored in lower case (see setUsername); login matches ignoring case.
    @Setter(AccessLevel.NONE)
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @ColumnDefault("true")
    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @ColumnDefault("0")
    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until", columnDefinition = "TIMESTAMPTZ")
    private LocalDateTime lockedUntil;

    @Column(name = "last_login_at", columnDefinition = "TIMESTAMPTZ")
    private LocalDateTime lastLoginAt;

    @ColumnDefault("now()")
    @Column(name = "password_changed_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private LocalDateTime passwordChangedAt;

    public UserAccount(Employee employee, String username, String passwordHash, LocalDateTime passwordChangedAt) {
        this.employee = employee;
        setUsername(username);
        this.passwordHash = passwordHash;
        this.passwordChangedAt = passwordChangedAt;
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.strip().toLowerCase(Locale.ROOT);
    }
}
