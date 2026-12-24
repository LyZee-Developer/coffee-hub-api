package com.coffeehub.vo.permission;

import com.coffeehub.constant.PermissionConstant;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of {@code POST /user-permissions}: the permissions to ADD to one login; it keeps the ones it has. */
@Getter
@Setter
@NoArgsConstructor
public class CreateUserPermissionsRequest {

    @NotNull(message = PermissionConstant.USER_ACCOUNT_REQUIRED)
    private Long userAccountId;

    @NotEmpty(message = PermissionConstant.PERMISSION_CODES_EMPTY)
    private List<@NotNull(message = PermissionConstant.PERMISSION_CODES_INVALID) String> permissionCodes;
}
