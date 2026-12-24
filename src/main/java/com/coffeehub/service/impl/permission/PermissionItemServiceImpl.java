package com.coffeehub.service.impl.permission;

import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.dto.PermissionItemsResponse;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Permission;
import com.coffeehub.model.PermissionItem;
import com.coffeehub.repository.PermissionItemRepository;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.service.PermissionItemService;
import com.coffeehub.util.PermissionItemUtils;
import com.coffeehub.util.StringUtils;
import com.coffeehub.vo.permission.PermissionItemsRequest;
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
public class PermissionItemServiceImpl implements PermissionItemService {

    private static final String ITEM_CODES_FIELD = "itemCodes";

    private final PermissionRepository permissionRepository;
    private final PermissionItemRepository permissionItemRepository;

    @Override
    public PermissionItemsResponse findByPermissionCode(String permissionCode) {
        return toResponse(getPermissionOrThrow(permissionCode));
    }

    @Override
    @Transactional
    public PermissionItemsResponse replace(String permissionCode, PermissionItemsRequest request) {
        Permission permission = getPermissionOrThrow(permissionCode);
        List<String> codes = request.getItemCodes().stream().map(StringUtils::toLowerCase).toList();
        if (codes.contains(permission.getCode())) {
            throw new ValidationFailedException(ITEM_CODES_FIELD, PermissionConstant.ITEM_IS_ITSELF);
        }
        List<Permission> chosen = getActivePermissions(codes);
        checkNoCircle(permission, codes);
        saveItems(permission, chosen);
        return toResponse(permission);
    }

    private Permission getPermissionOrThrow(String code) {
        return permissionRepository.findById(StringUtils.toLowerCase(code))
                .orElseThrow(ResourceNotFoundException::new);
    }

    private List<Permission> getActivePermissions(List<String> codes) {
        if (new HashSet<>(codes).size() != codes.size()) {
            throw new ValidationFailedException(ITEM_CODES_FIELD, PermissionConstant.PERMISSION_CODES_DUPLICATE);
        }
        List<Permission> permissions = permissionRepository.findAllById(codes).stream()
                .filter(Permission::isActive)
                .toList();
        if (permissions.size() != codes.size()) {
            throw new ValidationFailedException(ITEM_CODES_FIELD, PermissionConstant.PERMISSION_CODES_INVALID);
        }
        return permissions;
    }

    /** Rows of switched-off items count too: they come back when the item is switched on. */
    private void checkNoCircle(Permission permission, List<String> itemCodes) {
        List<PermissionItem> rows = permissionItemRepository.findByActiveTrue();
        if (PermissionItemUtils.withItems(itemCodes, rows).contains(permission.getCode())) {
            throw new ValidationFailedException(ITEM_CODES_FIELD, PermissionConstant.ITEM_MAKES_CIRCLE);
        }
    }

    private void saveItems(Permission permission, List<Permission> chosen) {
        Set<String> chosenCodes = chosen.stream().map(Permission::getCode).collect(Collectors.toSet());
        List<PermissionItem> rows = new ArrayList<>(permissionItemRepository.findByPermissionCode(permission.getCode()));
        Set<String> savedCodes = new HashSet<>();
        for (PermissionItem row : rows) {
            Permission item = row.getItem();
            savedCodes.add(item.getCode());
            if (item.isActive()) {
                row.setActive(chosenCodes.contains(item.getCode()));
            }
        }
        for (Permission item : chosen) {
            if (!savedCodes.contains(item.getCode())) {
                rows.add(new PermissionItem(permission, item));
            }
        }
        permissionItemRepository.saveAllAndFlush(rows);
    }

    private PermissionItemsResponse toResponse(Permission permission) {
        List<String> itemCodes = permissionItemRepository.findActiveItemCodesOf(permission.getCode());
        return new PermissionItemsResponse(permission.getCode(), itemCodes);
    }
}
