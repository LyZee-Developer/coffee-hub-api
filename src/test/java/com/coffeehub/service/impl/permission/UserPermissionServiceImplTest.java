package com.coffeehub.service.impl.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.UserPermissionsResponse;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Permission;
import com.coffeehub.model.PermissionItem;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.model.UserPermission;
import com.coffeehub.repository.PermissionItemRepository;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.repository.RolePermissionRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.repository.UserPermissionRepository;
import com.coffeehub.vo.permission.CreateUserPermissionsRequest;
import com.coffeehub.vo.permission.UpdateUserPermissionsRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/** The people here are made up. */
@ExtendWith(MockitoExtension.class)
class UserPermissionServiceImplTest {

    private static final Long ACCOUNT_ID = 7L;
    private static final Long ROLE_ID = 3L;

    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private UserPermissionRepository userPermissionRepository;
    @Mock
    private RolePermissionRepository rolePermissionRepository;
    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private PermissionItemRepository permissionItemRepository;

    private UserPermissionServiceImpl service;

    @BeforeEach
    void setUp() {
        PermissionRules rules = new PermissionRules(permissionRepository, permissionItemRepository);
        service = new UserPermissionServiceImpl(userAccountRepository, userPermissionRepository,
                rolePermissionRepository, permissionRepository, rules);
    }

    private static UserAccount account(Long id, String username, String nameEn, String roleCode) {
        Role role = new Role(roleCode, "តួនាទី");
        ReflectionTestUtils.setField(role, "id", ROLE_ID);
        Employee employee = new Employee(role, "ឈ្មោះ", Gender.OTHER);
        employee.setFullNameEn(nameEn);
        ReflectionTestUtils.setField(employee, "id", 1085L + id);
        UserAccount account = new UserAccount(employee, username, "fake-hash", LocalDateTime.of(2026, 12, 24, 0, 0));
        ReflectionTestUtils.setField(account, "id", id);
        return account;
    }

    private UserAccount storedAccount(String roleCode) {
        UserAccount account = account(ACCOUNT_ID, "dara2026", "Dara", roleCode);
        when(userAccountRepository.findWithEmployeeById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        return account;
    }

    private static Permission permission(String code, boolean active) {
        Permission permission = new Permission(code, null, "About " + code);
        permission.setActive(active);
        return permission;
    }

    private static UserPermission link(UserAccount account, Permission permission, boolean active) {
        UserPermission link = new UserPermission(account, permission);
        link.setActive(active);
        return link;
    }

    private static CreateUserPermissionsRequest createRequest(String... codes) {
        CreateUserPermissionsRequest request = new CreateUserPermissionsRequest();
        request.setUserAccountId(ACCOUNT_ID);
        request.setPermissionCodes(List.of(codes));
        return request;
    }

    private static UpdateUserPermissionsRequest updateRequest(String... codes) {
        UpdateUserPermissionsRequest request = new UpdateUserPermissionsRequest();
        request.setPermissionCodes(List.of(codes));
        return request;
    }

    @SuppressWarnings("unchecked")
    private List<UserPermission> savedLinks() {
        ArgumentCaptor<List<UserPermission>> saved = ArgumentCaptor.forClass(List.class);
        verify(userPermissionRepository).saveAllAndFlush(saved.capture());
        return saved.getValue();
    }

    @Test
    void findByUserAccountId_withoutARole_hasOnlyTheOwnPermissions() {
        storedAccount(RoleConstant.CASHIER).getEmployee().setRole(null);
        when(userPermissionRepository.findActiveCodesOf(ACCOUNT_ID)).thenReturn(List.of("branch.view"));

        UserPermissionsResponse response = service.findByUserAccountId(ACCOUNT_ID);

        assertThat(response.getRoleCode()).isNull();
        assertThat(response.isAllPermissions()).isFalse();
        assertThat(response.getRoleAllowedCodes()).isEmpty();
        assertThat(response.getAllowedCodes()).containsExactly("branch.view");
    }

    @Test
    void findByUserAccountId_separatesOwnAndRolePermissionsAndAddsItems() {
        storedAccount(RoleConstant.CASHIER);
        when(userPermissionRepository.findActiveCodesOf(ACCOUNT_ID)).thenReturn(List.of("report"));
        when(rolePermissionRepository.findActiveCodesOf(ROLE_ID)).thenReturn(List.of("order"));
        when(permissionItemRepository.findByActiveTrue()).thenReturn(List.of(
                new PermissionItem(permission("order", true), permission("order.create", true)),
                new PermissionItem(permission("report", true), permission("report.view", true)),
                new PermissionItem(permission("report", true), permission("report.off", false))));

        UserPermissionsResponse response = service.findByUserAccountId(ACCOUNT_ID);

        assertThat(response.getUserAccountId()).isEqualTo(7L);
        assertThat(response.getEmployeeId()).isEqualTo(1092L);
        assertThat(response.getUsername()).isEqualTo("dara2026");
        assertThat(response.isAllPermissions()).isFalse();
        assertThat(response.getPermissionCodes()).containsExactly("report");
        assertThat(response.getRoleAllowedCodes()).containsExactly("order", "order.create");
        assertThat(response.getAllowedCodes()).containsExactly("order", "order.create", "report", "report.view");
    }

    @Test
    void findByUserAccountId_adminAndOwnerHaveEverything() {
        when(permissionRepository.findActiveCodes()).thenReturn(List.of("a", "b"));
        for (String roleCode : RoleConstant.WITH_ALL_PERMISSIONS) {
            storedAccount(roleCode);

            UserPermissionsResponse response = service.findByUserAccountId(ACCOUNT_ID);

            assertThat(response.isAllPermissions()).isTrue();
            assertThat(response.getPermissionCodes()).containsExactly("a", "b");
            assertThat(response.getAllowedCodes()).containsExactly("a", "b");
        }
    }

    @Test
    void findByUserAccountId_unknownLogin_isNotFound() {
        when(userAccountRepository.findWithEmployeeById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByUserAccountId(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_addsAndReactivatesAndKeepsTheOthers() {
        UserAccount account = storedAccount(RoleConstant.CASHIER);
        Permission fresh = permission("new", true);
        Permission again = permission("again", true);
        UserPermission kept = link(account, permission("kept", true), true);
        UserPermission reactivated = link(account, again, false);
        when(permissionRepository.findAllById(List.of("new", "again"))).thenReturn(List.of(fresh, again));
        when(userPermissionRepository.findByUserAccountId(ACCOUNT_ID)).thenReturn(List.of(kept, reactivated));

        service.create(createRequest("NEW", "again"));

        assertThat(kept.isActive()).isTrue();
        assertThat(reactivated.isActive()).isTrue();
        List<UserPermission> saved = savedLinks();
        assertThat(saved).hasSize(3);
        assertThat(saved.get(2).getPermission()).isSameAs(fresh);
        assertThat(saved.get(2).getUserAccount()).isSameAs(account);
    }

    @Test
    void create_unknownLogin_is400OnTheField() {
        when(userAccountRepository.findWithEmployeeById(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(createRequest("a")))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> {
                    assertThat(ex.getFieldErrors().get(0).getField()).isEqualTo("userAccountId");
                    assertThat(ex.getFieldErrors().get(0).getMessage()).isEqualTo(PermissionConstant.USER_ACCOUNT_INVALID);
                });
    }

    @Test
    void createAndReplace_adminOrOwner_is409() {
        for (String roleCode : RoleConstant.WITH_ALL_PERMISSIONS) {
            storedAccount(roleCode);
            assertThatThrownBy(() -> service.create(createRequest("a")))
                    .isInstanceOfSatisfying(ConflictException.class,
                            ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.ROLE_PROTECTED));
            assertThatThrownBy(() -> service.replace(ACCOUNT_ID, updateRequest()))
                    .isInstanceOfSatisfying(ConflictException.class,
                            ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.ROLE_PROTECTED));
        }
        verify(userPermissionRepository, never()).saveAllAndFlush(any());
    }

    @Test
    void create_switchedOffPermission_is400() {
        storedAccount(RoleConstant.CASHIER);
        when(permissionRepository.findAllById(anyList())).thenReturn(List.of(permission("a", false)));

        assertThatThrownBy(() -> service.create(createRequest("a")))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(ex.getFieldErrors().get(0).getMessage())
                        .isEqualTo(PermissionConstant.PERMISSION_CODES_INVALID));
        verify(userPermissionRepository, never()).saveAllAndFlush(any());
    }

    @Test
    void replace_takesAwayWhatIsLeftOutWithoutDeleting() {
        UserAccount account = storedAccount(RoleConstant.CASHIER);
        Permission stays = permission("stays", true);
        UserPermission staying = link(account, stays, true);
        UserPermission leftOut = link(account, permission("left_out", true), true);
        UserPermission sleeping = link(account, permission("sleeping", false), true);
        when(permissionRepository.findAllById(List.of("stays"))).thenReturn(List.of(stays));
        when(userPermissionRepository.findByUserAccountId(ACCOUNT_ID)).thenReturn(List.of(staying, leftOut, sleeping));

        service.replace(ACCOUNT_ID, updateRequest("stays"));

        assertThat(savedLinks()).hasSize(3);
        assertThat(staying.isActive()).isTrue();
        assertThat(leftOut.isActive()).isFalse();
        assertThat(sleeping.isActive()).isTrue(); // its permission is switched off: the link waits for it
    }

    @Test
    void findAll_groupsPerLoginFiltersByNameAndReadsEachRoleOnce() {
        UserAccount dara = account(7L, "dara2026", "Dara", RoleConstant.CASHIER);
        UserAccount sok = account(8L, "sok2026", null, RoleConstant.CASHIER);
        when(userPermissionRepository.findAllActive(RoleConstant.WITH_ALL_PERMISSIONS)).thenReturn(List.of(
                link(dara, permission("a", true), true),
                link(dara, permission("b", true), true),
                link(sok, permission("a", true), true)));
        when(rolePermissionRepository.findActiveCodesOf(ROLE_ID)).thenReturn(List.of("order"));

        List<UserPermissionsResponse> all = service.findAll(null);

        assertThat(all).extracting(UserPermissionsResponse::getUsername).containsExactly("dara2026", "sok2026");
        assertThat(all.get(0).getPermissionCodes()).containsExactly("a", "b");
        assertThat(all.get(0).getAllowedCodes()).containsExactly("a", "b", "order");
        verify(rolePermissionRepository, times(1)).findActiveCodesOf(ROLE_ID);

        assertThat(service.findAll(" DARA ")).extracting(UserPermissionsResponse::getUserAccountId).containsExactly(7L);
        assertThat(service.findAll("nobody")).isEmpty();
    }
}
