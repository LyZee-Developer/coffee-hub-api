package com.coffeehub.service.impl.permission;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.RolePermissionsResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Permission;
import com.coffeehub.model.PermissionItem;
import com.coffeehub.model.Role;
import com.coffeehub.model.RolePermission;
import com.coffeehub.repository.PermissionItemRepository;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.repository.RolePermissionRepository;
import com.coffeehub.repository.RoleRepository;
import com.coffeehub.service.RolePermissionService;
import com.coffeehub.util.PermissionItemUtils;
import com.coffeehub.util.StringUtils;
import com.coffeehub.vo.permission.RolePermissionsRequest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RolePermissionServiceImpl implements RolePermissionService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionItemRepository permissionItemRepository;

    @Override
    public RolePermissionsResponse findByRoleId(Long roleId) {
        return toResponse(getRoleOrThrow(roleId));
    }

    @Override
    @Transactional
    public RolePermissionsResponse replace(Long roleId, RolePermissionsRequest request) {
        Role role = getRoleOrThrow(roleId);
        if (hasAllPermissions(role)) {
            throw new ConflictException(ErrorCode.ROLE_PROTECTED, PermissionConstant.ROLE_PROTECTED);
        }
        List<Permission> chosen = getActivePermissions(request.getPermissionCodes());
        saveLinks(role, chosen);
        return toResponse(role);
    }

    private Role getRoleOrThrow(Long roleId) {
        return roleRepository.findById(roleId).orElseThrow(ResourceNotFoundException::new);
    }

    /** ADMIN and OWNER always have everything, so they need no rows in role_permissions. */
    private static boolean hasAllPermissions(Role role) {
        return RoleConstant.ADMIN.equals(role.getCode()) || RoleConstant.OWNER.equals(role.getCode());
    }

    private List<Permission> getActivePermissions(List<String> requestedCodes) {
        List<String> codes = requestedCodes.stream().map(StringUtils::toLowerCase).toList();
        if (new HashSet<>(codes).size() != codes.size()) {
            throw new ValidationFailedException("permissionCodes", PermissionConstant.PERMISSION_CODES_DUPLICATE);
        }
        List<Permission> permissions = permissionRepository.findAllById(codes).stream()
                .filter(Permission::isActive)
                .toList();
        if (permissions.size() != codes.size()) {
            throw new ValidationFailedException("permissionCodes", PermissionConstant.PERMISSION_CODES_INVALID);
        }
        return permissions;
    }

    /**
     * Makes the role's active links exactly the chosen permissions, without deleting rows. Links to a permission
     * that is switched off are left alone, so the role gets it back when that permission is switched on again.
     */
    private void saveLinks(Role role, List<Permission> chosen) {
        Set<String> chosenCodes = chosen.stream().map(Permission::getCode).collect(Collectors.toSet());
        List<RolePermission> links = new ArrayList<>(rolePermissionRepository.findByRoleId(role.getId()));
        Set<String> linkedCodes = new HashSet<>();
        for (RolePermission link : links) {
            Permission permission = link.getPermission();
            linkedCodes.add(permission.getCode());
            if (permission.isActive()) {
                link.setActive(chosenCodes.contains(permission.getCode()));
            }
        }
        for (Permission permission : chosen) {
            if (!linkedCodes.contains(permission.getCode())) {
                links.add(new RolePermission(role, permission));
            }
        }
        rolePermissionRepository.saveAllAndFlush(links);
    }

    private RolePermissionsResponse toResponse(Role role) {
        if (hasAllPermissions(role)) {
            List<String> allCodes = permissionRepository.findActiveCodes();
            return new RolePermissionsResponse(role.getId(), role.getCode(), true, allCodes, allCodes);
        }
        List<String> selectedCodes = rolePermissionRepository.findActiveCodesOf(role.getId());
        return new RolePermissionsResponse(role.getId(), role.getCode(), false, selectedCodes, addItems(selectedCodes));
    }

    /** An item that is switched off is not given, and neither is anything inside it. */
    private List<String> addItems(List<String> selectedCodes) {
        List<PermissionItem> activeItems = permissionItemRepository.findByActiveTrue().stream()
                .filter(row -> row.getItem().isActive())
                .toList();
        return List.copyOf(PermissionItemUtils.withItems(selectedCodes, activeItems));
    }
}
