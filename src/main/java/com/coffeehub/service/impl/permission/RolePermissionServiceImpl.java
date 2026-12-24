package com.coffeehub.service.impl.permission;

import com.coffeehub.dto.RolePermissionsResponse;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.model.Permission;
import com.coffeehub.model.Role;
import com.coffeehub.model.RolePermission;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.repository.RolePermissionRepository;
import com.coffeehub.repository.RoleRepository;
import com.coffeehub.service.RolePermissionService;
import com.coffeehub.util.PermissionItemUtils;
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
    private final PermissionRules permissionRules;

    @Override
    public RolePermissionsResponse findByRoleId(Long roleId) {
        return toResponse(getRoleOrThrow(roleId));
    }

    @Override
    @Transactional
    public RolePermissionsResponse replace(Long roleId, RolePermissionsRequest request) {
        Role role = getRoleOrThrow(roleId);
        PermissionRules.checkNotProtected(role);
        List<Permission> chosen = permissionRules.getActivePermissions(request.getPermissionCodes());
        saveLinks(role, chosen);
        return toResponse(role);
    }

    private Role getRoleOrThrow(Long roleId) {
        return roleRepository.findById(roleId).orElseThrow(ResourceNotFoundException::new);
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
        if (PermissionRules.hasAllPermissions(role)) {
            List<String> allCodes = permissionRepository.findActiveCodes();
            return new RolePermissionsResponse(role.getId(), role.getCode(), true, allCodes, allCodes);
        }
        List<String> selectedCodes = rolePermissionRepository.findActiveCodesOf(role.getId());
        List<String> allowedCodes = List.copyOf(PermissionItemUtils.withItems(selectedCodes, permissionRules.findActiveItems()));
        return new RolePermissionsResponse(role.getId(), role.getCode(), false, selectedCodes, allowedCodes);
    }
}
