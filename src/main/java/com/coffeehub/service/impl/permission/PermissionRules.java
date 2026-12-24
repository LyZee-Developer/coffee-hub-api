package com.coffeehub.service.impl.permission;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Permission;
import com.coffeehub.model.PermissionItem;
import com.coffeehub.model.Role;
import com.coffeehub.repository.PermissionItemRepository;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.util.StringUtils;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Rules that are the same for giving permissions to a role and to one user. */
@Component
@RequiredArgsConstructor
class PermissionRules {

    private static final String PERMISSION_CODES_FIELD = "permissionCodes";

    private final PermissionRepository permissionRepository;
    private final PermissionItemRepository permissionItemRepository;

    /** ADMIN and OWNER always have everything, so they need no rows in role_permissions or user_permissions. */
    static boolean hasAllPermissions(Role role) {
        return role != null && RoleConstant.WITH_ALL_PERMISSIONS.contains(role.getCode());
    }

    static void checkNotProtected(Role role) {
        if (hasAllPermissions(role)) {
            throw new ConflictException(ErrorCode.ROLE_PROTECTED, PermissionConstant.ROLE_PROTECTED);
        }
    }

    /** The permissions with these codes; 400 when one is unknown, switched off or there twice. */
    List<Permission> getActivePermissions(List<String> requestedCodes) {
        List<String> codes = requestedCodes.stream().map(StringUtils::toLowerCase).toList();
        if (new HashSet<>(codes).size() != codes.size()) {
            throw new ValidationFailedException(PERMISSION_CODES_FIELD, PermissionConstant.PERMISSION_CODES_DUPLICATE);
        }
        List<Permission> permissions = permissionRepository.findAllById(codes).stream()
                .filter(Permission::isActive)
                .toList();
        if (permissions.size() != codes.size()) {
            throw new ValidationFailedException(PERMISSION_CODES_FIELD, PermissionConstant.PERMISSION_CODES_INVALID);
        }
        return permissions;
    }

    /** The items that count now. One that is switched off is not given, and neither is anything inside it. */
    List<PermissionItem> findActiveItems() {
        return permissionItemRepository.findByActiveTrue().stream()
                .filter(row -> row.getItem().isActive())
                .toList();
    }
}
