package com.coffeehub.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * What a role may do. {@code allPermissions} is true for ADMIN and OWNER, who always have everything.
 * {@code permissionCodes} are the selected ones; {@code allowedCodes} are those plus all their items.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RolePermissionsResponse {

    private Long roleId;
    private String roleCode;
    private boolean allPermissions;
    private List<String> permissionCodes;
    private List<String> allowedCodes;
}
