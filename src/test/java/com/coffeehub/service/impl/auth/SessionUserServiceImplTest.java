package com.coffeehub.service.impl.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.RoleConstant;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SessionUserServiceImplTest {

    private static final LocalDateTime PASSWORD_CHANGED = LocalDateTime.of(2026, 12, 13, 8, 0, 0, 600_000_000);
    private static final Instant EXP = Instant.parse("2026-12-13T20:30:00Z");

    @Mock
    private UserAccountRepository repository;

    @InjectMocks
    private SessionUserServiceImpl service;

    private void account(boolean enabled, boolean employeeActive) {
        Role role = new Role(RoleConstant.MANAGER, "អ្នកគ្រប់គ្រង");
        role.setNameEn("Manager");
        ReflectionTestUtils.setField(role, "id", 2L);
        Employee employee = new Employee(role, "សុខា", Gender.FEMALE);
        ReflectionTestUtils.setField(employee, "employeeCode", "EMP012");
        employee.setFullNameEn("Sokha");
        employee.setActive(employeeActive);
        ReflectionTestUtils.setField(employee, "id", 12L);
        UserAccount account = new UserAccount(employee, "sokha", "hash", PASSWORD_CHANGED);
        account.setEnabled(enabled);
        ReflectionTestUtils.setField(account, "id", 5L);
        when(repository.findForSession(5L)).thenReturn(Optional.of(account));
    }

    @Test
    void loadsThePrincipalForAnEnabledAccountAndActiveEmployee() {
        account(true, true);

        Optional<AuthenticatedUser> user = service.loadActiveUser(5L, 12L, 7L,
                Instant.parse("2026-12-13T08:30:00Z"), EXP);

        assertThat(user).hasValueSatisfying(u -> {
            assertThat(u.accountId()).isEqualTo(5L);
            assertThat(u.employeeId()).isEqualTo(12L);
            assertThat(u.employee().getEmployeeCode()).isEqualTo("EMP012");
            assertThat(u.employee().getUsername()).isEqualTo("sokha");
            assertThat(u.employee().getRole().getCode()).isEqualTo(RoleConstant.MANAGER);
            assertThat(u.roleCode()).isEqualTo(RoleConstant.MANAGER);
            assertThat(u.branchId()).isEqualTo(7L);
            assertThat(u.tokenExpiresAt()).isEqualTo(EXP);
        });
    }

    @Test
    void rejectsADisabledAccount() {
        account(false, true);
        assertThat(service.loadActiveUser(5L, 12L, null, Instant.parse("2026-12-13T08:30:00Z"), EXP)).isEmpty();
    }

    @Test
    void rejectsAnInactiveEmployee() {
        account(true, false);
        assertThat(service.loadActiveUser(5L, 12L, null, Instant.parse("2026-12-13T08:30:00Z"), EXP)).isEmpty();
    }

    @Test
    void rejectsATokenIssuedBeforeThePasswordChange() {
        account(true, true);
        assertThat(service.loadActiveUser(5L, 12L, null, Instant.parse("2026-12-13T07:59:59Z"), EXP)).isEmpty();
    }

    @Test
    void acceptsATokenIssuedInTheSameSecondAsThePasswordChange() {
        account(true, true); // password_changed_at is 08:00:00.600; iat only has second precision
        assertThat(service.loadActiveUser(5L, 12L, null, Instant.parse("2026-12-13T08:00:00Z"), EXP)).isPresent();
    }

    @Test
    void rejectsATokenWhoseEmployeeDoesNotBelongToTheAccount() {
        account(true, true);
        assertThat(service.loadActiveUser(5L, 99L, null, Instant.parse("2026-12-13T08:30:00Z"), EXP)).isEmpty();
    }

    @Test
    void rejectsAnUnknownAccount() {
        when(repository.findForSession(404L)).thenReturn(Optional.empty());
        assertThat(service.loadActiveUser(404L, 12L, null, Instant.parse("2026-12-13T08:30:00Z"), EXP)).isEmpty();
    }
}
