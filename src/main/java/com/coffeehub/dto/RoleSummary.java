package com.coffeehub.dto;

import com.coffeehub.model.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** api-contract (Feature 4) "SessionResponse": {@code nameEn} may be null. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoleSummary {

    private Long id;
    private String code;
    private String name;
    private String nameEn;

    public static RoleSummary from(Role role) {
        return new RoleSummary(role.getId(), role.getCode(), role.getName(), role.getNameEn());
    }
}
