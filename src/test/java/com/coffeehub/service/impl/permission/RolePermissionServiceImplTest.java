package com.coffeehub.service.impl.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.coffeehub.vo.permission.RolePermissionsRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RolePermissionServiceImplTest {

    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private RolePermissionRepository rolePermissionRepository;
    @Mock
    private PermissionItemRepository permissionItemRepository;

    private RolePermissionServiceImpl service;

    @BeforeEach
    void setUp() {
        PermissionRules rules = new PermissionRules(permissionRepository, permissionItemRepository);
        service = new RolePermissionServiceImpl(roleRepository, permissionRepository, rolePermissionRepository, rules);
    }

    private Role storedRole(String code) {
        Role role = new Role(code, "តួនាទី");
        ReflectionTestUtils.setField(role, "id", 3L);
        when(roleRepository.findById(3L)).thenReturn(Optional.of(role));
        return role;
    }

    private static Permission permission(String code, boolean active) {
        Permission permission = new Permission(code, null, "About " + code);
        permission.setActive(active);
        return permission;
    }

    private static RolePermission link(Role role, Permission permission, boolean active) {
        RolePermission link = new RolePermission(role, permission);
        link.setActive(active);
        return link;
    }

    private static RolePermissionsRequest request(String... codes) {
        RolePermissionsRequest request = new RolePermissionsRequest();
        request.setPermissionCodes(List.of(codes));
        return request;
    }

    @Test
    void findByRoleId_adminAndOwnerHaveEveryActivePermission() {
        when(permissionRepository.findActiveCodes()).thenReturn(List.of("a_view", "b_view"));
        for (String code : new String[] {RoleConstant.ADMIN, RoleConstant.OWNER}) {
            storedRole(code);

            RolePermissionsResponse response = service.findByRoleId(3L);

            assertThat(response.isAllPermissions()).isTrue();
            assertThat(response.getPermissionCodes()).containsExactly("a_view", "b_view");
            assertThat(response.getAllowedCodes()).containsExactly("a_view", "b_view");
        }
    }

    @Test
    void findByRoleId_unknownRole_isNotFound() {
        when(roleRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByRoleId(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findByRoleId_addsItemsOfItemsButNothingInsideASwitchedOffItem() {
        storedRole(RoleConstant.CASHIER);
        Permission hr = permission("hr", true);
        Permission employee = permission("employee", true);
        Permission off = permission("off", false);
        when(rolePermissionRepository.findActiveCodesOf(3L)).thenReturn(List.of("hr"));
        when(permissionItemRepository.findByActiveTrue()).thenReturn(List.of(
                new PermissionItem(hr, employee),
                new PermissionItem(employee, permission("employee.view", true)),
                new PermissionItem(hr, off),
                new PermissionItem(off, permission("inside.off", true)),
                new PermissionItem(permission("other", true), permission("other.view", true))));

        RolePermissionsResponse response = service.findByRoleId(3L);

        assertThat(response.getPermissionCodes()).containsExactly("hr");
        assertThat(response.getAllowedCodes()).containsExactly("employee", "employee.view", "hr");
    }

    @Test
    @SuppressWarnings("unchecked")
    void replace_addsReactivatesAndSwitchesOffWithoutDeleting() {
        Role cashier = storedRole(RoleConstant.CASHIER);
        Permission fresh = permission("new", true);
        Permission again = permission("again", true);
        RolePermission removed = link(cashier, permission("removed", true), true);
        RolePermission reactivated = link(cashier, again, false);
        RolePermission sleeping = link(cashier, permission("sleeping", false), true);
        when(permissionRepository.findAllById(List.of("new", "again"))).thenReturn(List.of(fresh, again));
        when(rolePermissionRepository.findByRoleId(3L)).thenReturn(List.of(removed, reactivated, sleeping));
        when(rolePermissionRepository.findActiveCodesOf(3L)).thenReturn(List.of("again", "new"));

        RolePermissionsResponse response = service.replace(3L, request("NEW", "again"));

        assertThat(response.getPermissionCodes()).containsExactly("again", "new");
        assertThat(removed.isActive()).isFalse();
        assertThat(reactivated.isActive()).isTrue();
        assertThat(sleeping.isActive()).isTrue(); // its permission is switched off: the link waits for it
        ArgumentCaptor<List<RolePermission>> saved = ArgumentCaptor.forClass(List.class);
        verify(rolePermissionRepository).saveAllAndFlush(saved.capture());
        assertThat(saved.getValue()).hasSize(4);
        assertThat(saved.getValue().get(3).getPermission()).isSameAs(fresh);
    }

    @Test
    void replace_adminOrOwner_is409() {
        for (String code : new String[] {RoleConstant.ADMIN, RoleConstant.OWNER}) {
            storedRole(code);
            assertThatThrownBy(() -> service.replace(3L, request()))
                    .isInstanceOfSatisfying(ConflictException.class,
                            ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.ROLE_PROTECTED));
        }
        verify(rolePermissionRepository, never()).saveAllAndFlush(any());
    }

    @Test
    void replace_sameCodeTwiceIgnoringCase_is400() {
        storedRole(RoleConstant.CASHIER);

        assertThatThrownBy(() -> service.replace(3L, request("a_view", "A_VIEW")))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(ex.getFieldErrors().get(0).getMessage())
                        .isEqualTo(PermissionConstant.PERMISSION_CODES_DUPLICATE));
    }

    @Test
    void replace_inactivePermission_is400() {
        storedRole(RoleConstant.CASHIER);
        when(permissionRepository.findAllById(anyList())).thenReturn(List.of(permission("a_view", false)));

        assertThatThrownBy(() -> service.replace(3L, request("a_view")))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(ex.getFieldErrors().get(0).getMessage())
                        .isEqualTo(PermissionConstant.PERMISSION_CODES_INVALID));
        verify(rolePermissionRepository, never()).saveAllAndFlush(any());
    }
}
