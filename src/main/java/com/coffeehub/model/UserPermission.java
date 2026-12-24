package com.coffeehub.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

/** One extra permission of one login, on top of what its role may do. Taking it away switches the row off. */
@Entity
// Unique rule and index: Flyway V8__20261224_2330_add_user_permission_rules.sql.
@Table(name = "user_permissions")
@Getter
@Setter
@NoArgsConstructor
public class UserPermission extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount userAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permission_code", nullable = false)
    private Permission permission;

    @ColumnDefault("true")
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public UserPermission(UserAccount userAccount, Permission permission) {
        this.userAccount = userAccount;
        this.permission = permission;
    }
}
