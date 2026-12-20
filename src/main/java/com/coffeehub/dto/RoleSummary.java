package com.coffeehub.dto;

import com.coffeehub.model.Role;

/** api-contract (Feature 4) "SessionResponse": {@code nameEn} may be null. */
public record RoleSummary(Long id, String code, String name, String nameEn) {

    public static RoleSummary from(Role role) {
        return new RoleSummary(role.getId(), role.getCode(), role.getName(), role.getNameEn());
    }
}
