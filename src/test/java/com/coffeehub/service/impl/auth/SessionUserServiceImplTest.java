package com.coffeehub.service.impl.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.model.Business;
import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SessionUserServiceImplTest {

    private static final Instant PASSWORD_CHANGED = Instant.parse("2026-12-13T08:00:00.600Z");
    private static final Instant EXP = Instant.parse("2026-12-13T20:30:00Z");

    @Mock
    private UserAccountRepository repository;

    @InjectMocks
    private SessionUserServiceImpl service;

    private UserAccount account(boolean enabled, boolean employeeActive) {
        Business business = new Business("Demo Coffee Co.");
        ReflectionTestUtils.setField(business, "id", 3L);
        Employee employee = new Employee(business, "Sokha Chan", "sokha@example.test", "012", EmployeeRole.MANAGER,
                employeeActive);
        ReflectionTestUtils.setField(employee, "id", 12L);
        UserAccount account = new UserAccount(employee, "hash", enabled, PASSWORD_CHANGED);
        ReflectionTestUtils.setField(account, "id", 5L);
        when(repository.findForSession(5L)).thenReturn(Optional.of(account));
        return account;
    }

    @Test
    void loadsThePrincipalForAnEnabledAccountAndActiveEmployee() {
        account(true, true);

        Optional<AuthenticatedUser> user = service.loadActiveUser(5L, 12L, 7L,
                Instant.parse("2026-12-13T08:30:00Z"), EXP);

        assertThat(user).hasValueSatisfying(u -> {
            assertThat(u.accountId()).isEqualTo(5L);
            assertThat(u.employeeId()).isEqualTo(12L);
            assertThat(u.businessId()).isEqualTo(3L);
            assertThat(u.businessName()).isEqualTo("Demo Coffee Co.");
            assertThat(u.role()).isEqualTo(EmployeeRole.MANAGER);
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
        account(true, true);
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

    @Test
    void thePrincipalCarriesThePendingPasswordChangeFlag() {
        UserAccount account = account(true, true);
        Instant iat = Instant.parse("2026-12-13T08:30:00Z");

        assertThat(service.loadActiveUser(5L, 12L, null, iat, EXP)).hasValueSatisfying(
                u -> assertThat(u.passwordChangeRequired()).isFalse());
        account.setMustChangePassword(true);
        assertThat(service.loadActiveUser(5L, 12L, null, iat, EXP)).hasValueSatisfying(
                u -> assertThat(u.passwordChangeRequired()).isTrue());
    }

    @Test
    void aTokenIssuedInTheSameSecondAsThePasswordChangeIsAccepted() {
        account(true, true); // password_changed_at 08:00:00.600
        assertThat(service.loadActiveUser(5L, 12L, null, Instant.parse("2026-12-13T08:00:00Z"), EXP)).isPresent();
    }
}

