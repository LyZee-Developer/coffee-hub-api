package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Fixed catalogue of permissions (rows are added with the features that use them). Hibernate creates the table. */
@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
public class Permission {

    @Id
    @Column(name = "code", length = 50)
    private String code;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    public Permission(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
