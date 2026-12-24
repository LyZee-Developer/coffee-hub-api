package com.coffeehub.service.impl.permission;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Permission;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.service.PermissionService;
import com.coffeehub.specification.PermissionSpecification;
import com.coffeehub.specification.filter.PermissionRequestFilter;
import com.coffeehub.util.StringUtils;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.permission.CreatePermissionRequest;
import com.coffeehub.vo.permission.UpdatePermissionRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PermissionServiceImpl implements PermissionService {

    private final PermissionRepository permissionRepository;

    @Override
    public List<PermissionResponse> findAll(PermissionRequestFilter filter) {
        Sort byCode = Sort.by(PermissionConstant.SORT_FIELD);
        return permissionRepository.findAll(PermissionSpecification.of(filter), byCode).stream()
                .map(PermissionResponse::from)
                .toList();
    }

    @Override
    public PermissionResponse findByCode(String code) {
        return PermissionResponse.from(getOneOrThrow(code));
    }

    @Override
    @Transactional
    public PermissionResponse create(CreatePermissionRequest request) {
        String code = StringUtils.toLowerCase(request.getCode());
        if (permissionRepository.existsById(code)) {
            throw new ConflictException(ErrorCode.PERMISSION_CODE_TAKEN, "code", PermissionConstant.CODE_TAKEN);
        }
        Permission parent = getActiveParent(request.getParentCode());
        Permission permission = new Permission(code, parent, request.getDescription());
        Permission saved = permissionRepository.saveAndFlush(permission);
        return PermissionResponse.from(saved);
    }

    @Override
    @Transactional
    public PermissionResponse update(String code, UpdatePermissionRequest request) {
        Permission permission = getOneOrThrow(code);
        if (!hasParent(permission, request.getParentCode())) {
            Permission newParent = getActiveParent(request.getParentCode());
            checkNoCircle(permission, newParent);
            permission.setParent(newParent);
        }
        permission.setDescription(request.getDescription());
        Permission saved = permissionRepository.saveAndFlush(permission);
        return PermissionResponse.from(saved);
    }

    /** An active permission always has an active parent, so a parent goes off last and comes on first. */
    @Override
    @Transactional
    public PermissionResponse changeStatus(String code, StatusRequest request) {
        Permission permission = getOneOrThrow(code);
        boolean active = request.getActive();
        if (!active && permissionRepository.existsByParentCodeAndActiveTrue(permission.getCode())) {
            throw new ConflictException(ErrorCode.PERMISSION_HAS_ACTIVE_CHILDREN, "active",
                    PermissionConstant.HAS_ACTIVE_CHILDREN);
        }
        Permission parent = permission.getParent();
        if (active && parent != null && !parent.isActive()) {
            throw new ConflictException(ErrorCode.PERMISSION_PARENT_INACTIVE, "active",
                    PermissionConstant.PARENT_INACTIVE);
        }
        permission.setActive(active);
        Permission saved = permissionRepository.saveAndFlush(permission);
        return PermissionResponse.from(saved);
    }

    private Permission getOneOrThrow(String code) {
        return permissionRepository.findById(StringUtils.toLowerCase(code))
                .orElseThrow(ResourceNotFoundException::new);
    }

    /** Null means top level. */
    private Permission getActiveParent(String parentCode) {
        if (parentCode == null) {
            return null;
        }
        return permissionRepository.findById(StringUtils.toLowerCase(parentCode))
                .filter(Permission::isActive)
                .orElseThrow(() -> new ValidationFailedException("parentCode", PermissionConstant.PARENT_INVALID));
    }

    private static boolean hasParent(Permission permission, String parentCode) {
        Permission parent = permission.getParent();
        String currentCode = parent == null ? null : parent.getCode();
        return StringUtils.equalsIgnoreCase(currentCode, parentCode);
    }

    private static void checkNoCircle(Permission permission, Permission newParent) {
        Permission ancestor = newParent;
        while (ancestor != null) {
            if (ancestor.getCode().equals(permission.getCode())) {
                throw new ValidationFailedException("parentCode", PermissionConstant.PARENT_IS_ITSELF_OR_BELOW);
            }
            ancestor = ancestor.getParent();
        }
    }
}
