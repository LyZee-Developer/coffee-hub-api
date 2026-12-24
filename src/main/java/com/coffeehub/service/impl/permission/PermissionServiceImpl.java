package com.coffeehub.service.impl.permission;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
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
        Permission permission = new Permission(code, request.getDescription());
        Permission saved = permissionRepository.saveAndFlush(permission);
        return PermissionResponse.from(saved);
    }

    @Override
    @Transactional
    public PermissionResponse update(String code, UpdatePermissionRequest request) {
        Permission permission = getOneOrThrow(code);
        permission.setDescription(request.getDescription());
        Permission saved = permissionRepository.saveAndFlush(permission);
        return PermissionResponse.from(saved);
    }

    /** Roles that have the permission lose it while it is off and get it back when it is on again. */
    @Override
    @Transactional
    public PermissionResponse changeStatus(String code, StatusRequest request) {
        Permission permission = getOneOrThrow(code);
        permission.setActive(request.getActive());
        Permission saved = permissionRepository.saveAndFlush(permission);
        return PermissionResponse.from(saved);
    }

    private Permission getOneOrThrow(String code) {
        return permissionRepository.findById(StringUtils.toLowerCase(code))
                .orElseThrow(ResourceNotFoundException::new);
    }
}
