package com.coffeehub.service.impl.permission;

import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.UserPermissionsResponse;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Permission;
import com.coffeehub.model.PermissionItem;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.model.UserPermission;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.repository.RolePermissionRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.repository.UserPermissionRepository;
import com.coffeehub.service.UserPermissionService;
import com.coffeehub.util.PermissionItemUtils;
import com.coffeehub.util.StringUtils;
import com.coffeehub.vo.permission.CreateUserPermissionsRequest;
import com.coffeehub.vo.permission.UpdateUserPermissionsRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserPermissionServiceImpl implements UserPermissionService {

    private final UserAccountRepository userAccountRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final PermissionRules permissionRules;

    @Override
    public List<UserPermissionsResponse> findAll(String search) {
        List<PermissionItem> items = permissionRules.findActiveItems();
        // Many users share a role, so each role's permissions are read only once.
        Map<Long, List<String>> codesByRoleId = new HashMap<>();
        List<UserPermissionsResponse> responses = new ArrayList<>();
        for (List<UserPermission> links : findLinksPerAccount()) {
            UserAccount account = links.get(0).getUserAccount();
            if (!matches(account, search)) {
                continue;
            }
            List<String> ownCodes = links.stream().map(link -> link.getPermission().getCode()).toList();
            Role role = account.getEmployee().getRole();
            List<String> roleCodes = role == null
                    ? List.of()
                    : codesByRoleId.computeIfAbsent(role.getId(), rolePermissionRepository::findActiveCodesOf);
            responses.add(toResponse(account, ownCodes, roleCodes, items));
        }
        return responses;
    }

    @Override
    public UserPermissionsResponse findByUserAccountId(Long userAccountId) {
        return toResponse(getAccountOrThrow(userAccountId));
    }

    @Override
    @Transactional
    public UserPermissionsResponse create(CreateUserPermissionsRequest request) {
        // The id is a field the person picked, not part of the URL: an unknown one is 400 on that field, not 404.
        UserAccount account = userAccountRepository.findWithEmployeeById(request.getUserAccountId())
                .orElseThrow(() -> new ValidationFailedException("userAccountId", PermissionConstant.USER_ACCOUNT_INVALID));
        PermissionRules.checkNotProtected(account.getEmployee().getRole());
        List<Permission> chosen = permissionRules.getActivePermissions(request.getPermissionCodes());

        List<UserPermission> links = findLinks(account);
        give(account, chosen, links);
        userPermissionRepository.saveAllAndFlush(links);
        return toResponse(account);
    }

    @Override
    @Transactional
    public UserPermissionsResponse replace(Long userAccountId, UpdateUserPermissionsRequest request) {
        UserAccount account = getAccountOrThrow(userAccountId);
        PermissionRules.checkNotProtected(account.getEmployee().getRole());
        List<Permission> chosen = permissionRules.getActivePermissions(request.getPermissionCodes());

        List<UserPermission> links = findLinks(account);
        takeAwayAll(links);
        give(account, chosen, links);
        userPermissionRepository.saveAllAndFlush(links);
        return toResponse(account);
    }

    private UserAccount getAccountOrThrow(Long userAccountId) {
        return userAccountRepository.findWithEmployeeById(userAccountId).orElseThrow(ResourceNotFoundException::new);
    }

    /** A list we may add to. */
    private List<UserPermission> findLinks(UserAccount account) {
        return new ArrayList<>(userPermissionRepository.findByUserAccountId(account.getId()));
    }

    /**
     * Switches the links off without deleting rows. A link to a permission that is switched off is left alone,
     * so the user gets it back when that permission is switched on again.
     */
    private static void takeAwayAll(List<UserPermission> links) {
        links.stream()
                .filter(link -> link.getPermission().isActive())
                .forEach(link -> link.setActive(false));
    }

    /** Switches on the link to each chosen permission; adds one where the user never had it. */
    private static void give(UserAccount account, List<Permission> chosen, List<UserPermission> links) {
        Map<String, UserPermission> linksByCode = links.stream()
                .collect(Collectors.toMap(link -> link.getPermission().getCode(), link -> link));
        for (Permission permission : chosen) {
            UserPermission link = linksByCode.get(permission.getCode());
            if (link == null) {
                links.add(new UserPermission(account, permission));
            } else {
                link.setActive(true);
            }
        }
    }

    /** The active links of every login that has some, one list per login, sorted by username. */
    private List<List<UserPermission>> findLinksPerAccount() {
        Map<Long, List<UserPermission>> linksByAccountId = userPermissionRepository
                .findAllActive(RoleConstant.WITH_ALL_PERMISSIONS).stream()
                .collect(Collectors.groupingBy(link -> link.getUserAccount().getId(), LinkedHashMap::new, Collectors.toList()));
        return List.copyOf(linksByAccountId.values());
    }

    private static boolean matches(UserAccount account, String search) {
        String text = StringUtils.stripToNull(search);
        if (text == null) {
            return true;
        }
        Employee employee = account.getEmployee();
        return StringUtils.containsIgnoreCase(account.getUsername(), text)
                || StringUtils.containsIgnoreCase(employee.getFullName(), text)
                || StringUtils.containsIgnoreCase(employee.getFullNameEn(), text);
    }

    private UserPermissionsResponse toResponse(UserAccount account) {
        Role role = account.getEmployee().getRole();
        if (PermissionRules.hasAllPermissions(role)) {
            return UserPermissionsResponse.withEverything(account, permissionRepository.findActiveCodes());
        }
        List<String> ownCodes = userPermissionRepository.findActiveCodesOf(account.getId());
        List<String> roleCodes = role == null ? List.of() : rolePermissionRepository.findActiveCodesOf(role.getId());
        return toResponse(account, ownCodes, roleCodes, permissionRules.findActiveItems());
    }

    private static UserPermissionsResponse toResponse(UserAccount account, List<String> ownCodes,
            List<String> roleCodes, List<PermissionItem> items) {
        List<String> selectedCodes = new ArrayList<>(roleCodes);
        selectedCodes.addAll(ownCodes);
        return UserPermissionsResponse.withLists(
                account,
                ownCodes,
                List.copyOf(PermissionItemUtils.withItems(roleCodes, items)),
                List.copyOf(PermissionItemUtils.withItems(selectedCodes, items)));
    }
}
