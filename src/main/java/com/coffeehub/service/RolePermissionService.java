package com.coffeehub.service;

import com.coffeehub.dto.RolePermissionsResponse;
import com.coffeehub.vo.permission.RolePermissionsRequest;

/** Which permissions a role has. */
public interface RolePermissionService {

    RolePermissionsResponse findByRoleId(Long roleId);

    RolePermissionsResponse replace(Long roleId, RolePermissionsRequest request);
}
