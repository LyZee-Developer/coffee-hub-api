package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

/** Something a role may do in the app. Created and changed by ADMIN users (owner's choice 2026-12-23). */
@Entity
// Index on parent_code: Flyway V4.
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
public class Permission extends AuditableEntity {

    // Saved in lower case by the service; never changed after creation, because other rows point to it.
    @Id
    @Column(name = "code", length = 50)
    private String code;

    // The permission this one is grouped under; null = top level.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_code", foreignKey = @ForeignKey(name = "fk_permissions_parent"))
    private Permission parent;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @ColumnDefault("true")
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Permission(String code, Permission parent, String description) {
        this.code = code;
        this.parent = parent;
        this.description = description;
    }
}
