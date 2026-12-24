package com.coffeehub.service;

import com.coffeehub.dto.UserPermissionsResponse;
import com.coffeehub.vo.permission.CreateUserPermissionsRequest;
import com.coffeehub.vo.permission.UpdateUserPermissionsRequest;
import java.util.List;

/** The extra permissions of one login, on top of its role (user-permission-api-design.md). */
public interface UserPermissionService {

    /** The logins with at least one permission of their own. {@code search} may be null. */
    List<UserPermissionsResponse> findAll(String search);

    UserPermissionsResponse findByUserAccountId(Long userAccountId);

    /** Adds permissions; the login keeps the ones it already has. */
    UserPermissionsResponse create(CreateUserPermissionsRequest request);

    /** Makes the login's own permissions exactly this list. */
    UserPermissionsResponse replace(Long userAccountId, UpdateUserPermissionsRequest request);
}
