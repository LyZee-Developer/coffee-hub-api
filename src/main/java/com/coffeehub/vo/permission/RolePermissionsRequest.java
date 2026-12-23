package com.coffeehub.vo.permission;

import com.coffeehub.constant.PermissionConstant;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of {@code PUT /roles/{id}/permissions}: the role's complete new list; an empty list removes everything. */
@Getter
@Setter
@NoArgsConstructor
public class RolePermissionsRequest {

    @NotNull(message = PermissionConstant.PERMISSION_CODES_REQUIRED)
    private List<@NotNull(message = PermissionConstant.PERMISSION_CODES_INVALID) String> permissionCodes;
}
