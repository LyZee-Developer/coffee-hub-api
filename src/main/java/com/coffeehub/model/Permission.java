package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
public class Permission extends AuditableEntity {

    @Id
    @Column(name = "code", length = 50)
    private String code;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @ColumnDefault("true")
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Permission(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
