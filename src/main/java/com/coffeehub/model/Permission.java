package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One thing a role may do, identified by its code. No rows yet: permissions arrive with the features that use them. */
@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Permission {

    @Id
    @Setter(AccessLevel.NONE)
    @Column(name = "code", length = 50)
    private String code;

    @Column(name = "permission_group", nullable = false, length = 30)
    private String permissionGroup;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    public Permission(String code, String permissionGroup, String description) {
        this.code = code;
        this.permissionGroup = permissionGroup;
        this.description = description;
    }
}
