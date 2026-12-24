package com.coffeehub.service.impl.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.config.AuthProperties;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.exception.AccountDisabledException;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.exception.InvalidCredentialsException;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.vo.auth.LoginRequest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-13T08:30:00Z");
    /** The same moment as the entity columns store it: UTC LocalDateTime. */
    private static final LocalDateTime NOW_UTC = LocalDateTime.of(2026, 12, 13, 8, 30);
    private static final String DUMMY = "dummy-hash";
    private static final String HASH = "real-hash";
    private static final long ACCOUNT_ID = 5L;
    private static final long EMPLOYEE_ID = 12L;
    private static final BranchSummary RIVERSIDE = new BranchSummary(7L, "RS-01", "មាត់ទន្លេ", "Riverside");
    private static final BranchSummary TOUL_KORK = new BranchSummary(8L, "TK-01", "ទួលគោក", null);

    @Mock
    private UserAccountRepository accounts;
    @Mock
    private BranchRepository branches;
    @Mock
    private BusinessSettingsRepository businessSettings;
    @Mock
    private PasswordEncoder encoder;

    private final AuthProperties properties =
            new AuthProperties(5, Duration.ofMinutes(15));

    @BeforeEach
    void stubEncoder() {
        when(encoder.encode(any())).thenReturn(DUMMY);
        when(encoder.matches("right", HASH)).thenReturn(true);
        when(encoder.matches("wrong", HASH)).thenReturn(false);
        BusinessSettings settings = new BusinessSettings();
        ReflectionTestUtils.setField(settings, "name", "ហាងកាហ្វេ");
        ReflectionTestUtils.setField(settings, "nameEn", "Coffee Hub");
        when(businessSettings.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.of(settings));
    }

    private AuthServiceImpl serviceAt(Instant now) {
        return new AuthServiceImpl(accounts, branches, businessSettings, encoder, properties, Clock.fixed(now, ZoneOffset.UTC));
    }

    private UserAccount account(String roleCode, boolean enabled, boolean employeeActive, LocalDateTime lockedUntil) {
        Role role = new Role(roleCode, "តួនាទី");
        ReflectionTestUtils.setField(role, "id", 2L);
        Employee employee = new Employee(role, "សុខា", Gender.FEMALE);
        ReflectionTestUtils.setField(employee, "employeeCode", "EMP012");
        employee.setFullNameEn("Sokha");
        employee.setActive(employeeActive);
        ReflectionTestUtils.setField(employee, "id", EMPLOYEE_ID);
        UserAccount account = new UserAccount(employee, "sokha", HASH, NOW_UTC.minusDays(1));
        account.setEnabled(enabled);
        ReflectionTestUtils.setField(account, "id", ACCOUNT_ID);
        ReflectionTestUtils.setField(account, "lockedUntil", lockedUntil);
        when(accounts.findForLogin("sokha")).thenReturn(Optional.of(account));
        return account;
    }

    private static LoginRequest login(String password) {
        LoginRequest request = new LoginRequest();
        request.setUsername("sokha");
        request.setPassword(password);
        return request;
    }

    // --- login: success and branches ---------------------------------------------------------------

    @Test
    void loginWithoutARole_getsOnlyTheAssignedBranches() {
        account(RoleConstant.CASHIER, true, true, null).getEmployee().setRole(null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of(RIVERSIDE));

        SessionResponse session = serviceAt(NOW).login(login("right"));

        assertThat(session.getEmployee().getRole()).isNull();
        assertThat(session.getBranches()).containsExactly(RIVERSIDE);
    }

    @Test
    void successfulLoginWithOneBranchSelectsIt() {
        account(RoleConstant.CASHIER, true, true, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of(RIVERSIDE));

        SessionResponse session = serviceAt(NOW).login(login("right"));

        assertThat(session.getEmployee().getId()).isEqualTo(EMPLOYEE_ID);
        assertThat(session.getEmployee().getEmployeeCode()).isEqualTo("EMP012");
        assertThat(session.getEmployee().getFullName()).isEqualTo("សុខា");
        assertThat(session.getEmployee().getFullNameEn()).isEqualTo("Sokha");
        assertThat(session.getEmployee().getUsername()).isEqualTo("sokha");
        assertThat(session.getEmployee().getRole().getCode()).isEqualTo(RoleConstant.CASHIER);
        assertThat(session.getBusiness().getName()).isEqualTo("ហាងកាហ្វេ");
        assertThat(session.getBusiness().getNameEn()).isEqualTo("Coffee Hub");
        assertThat(session.getBranches()).containsExactly(RIVERSIDE);
        assertThat(session.getCurrentBranch()).isEqualTo(RIVERSIDE);
        verify(accounts).recordSuccessfulLogin(ACCOUNT_ID, NOW_UTC);
    }

    @Test
    void loginWithSeveralBranchesLeavesTheCurrentBranchUnset() {
        account(RoleConstant.MANAGER, true, true, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID))
                .thenReturn(List.of(RIVERSIDE, TOUL_KORK));

        SessionResponse session = serviceAt(NOW).login(login("right"));

        assertThat(session.getBranches()).hasSize(2);
        assertThat(session.getCurrentBranch()).isNull();
    }

    @Test
    void loginWithNoBranchesStillSucceeds() {
        account(RoleConstant.CASHIER, true, true, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of());

        SessionResponse session = serviceAt(NOW).login(login("right"));

        assertThat(session.getBranches()).isEmpty();
        assertThat(session.getCurrentBranch()).isNull();
    }

    @Test
    void ownerGetsEveryActiveBranchAndNeverTheAssignmentQuery() {
        account(RoleConstant.OWNER, true, true, null);
        when(branches.findAllActive())
                .thenReturn(List.of(new BranchSummary(1L, "DT-01", "ក", null), new BranchSummary(2L, "RS-01", "ខ", null)));

        SessionResponse session = serviceAt(NOW).login(login("right"));

        assertThat(session.getBranches()).hasSize(2);
        verify(branches, never()).findActiveAssignedTo(anyLong());
    }

    @Test
    void nonOwnersNeverUseTheOwnerQuery() {
        account(RoleConstant.MANAGER, true, true, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of());

        serviceAt(NOW).login(login("right"));

        verify(branches, never()).findAllActive();
    }

    // --- login: failures ------------------------------------------------------------------------

    @Test
    void unknownUsernameStillRunsBcryptAgainstTheDummyHashAndGivesTheGenericError() {
        when(accounts.findForLogin("sokha")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt(NOW).login(login("whatever")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(encoder).matches("whatever", DUMMY);
        verify(accounts, never()).incrementFailedAttempts(anyLong(), any());
        verify(accounts, never()).lock(anyLong(), any(), any());
    }

    @Test
    void wrongPasswordIsCountedButDoesNotLockBeforeTheFifthFailure() {
        account(RoleConstant.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW_UTC)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(4);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts).incrementFailedAttempts(ACCOUNT_ID, NOW_UTC);
        verify(accounts, never()).lock(anyLong(), any(), any());
        verify(accounts, never()).recordSuccessfulLogin(anyLong(), any());
    }

    @Test
    void theFifthWrongPasswordLocksTheAccountForFifteenMinutes() {
        account(RoleConstant.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW_UTC)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(5);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts).lock(ACCOUNT_ID, NOW_UTC.plus(Duration.ofMinutes(15)), NOW_UTC);
    }

    @Test
    void aConcurrentLockMeansNothingIsCountedOrExtended() {
        account(RoleConstant.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW_UTC)).thenReturn(0);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts, never()).lock(anyLong(), any(), any());
    }

    @Test
    void wrongPasswordWhileLockedGivesTheGenericErrorAndNeitherCountsNorExtends() {
        account(RoleConstant.MANAGER, true, true, NOW_UTC.plusSeconds(60));

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts, never()).incrementFailedAttempts(anyLong(), any());
        verify(accounts, never()).lock(anyLong(), any(), any());
    }

    @Test
    void rightPasswordWhileLockedIsRefusedWithTheLockEndAndNothingIsReset() {
        LocalDateTime lockedUntil = NOW_UTC.plusSeconds(1);
        account(RoleConstant.MANAGER, true, true, lockedUntil);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOfSatisfying(AccountLockedException.class,
                        ex -> assertThat(ex.getLockedUntil()).isEqualTo(NOW.plusSeconds(1)));

        verify(accounts, never()).recordSuccessfulLogin(anyLong(), any());
    }

    @Test
    void theLockEndsExactlyAtLockedUntil() {
        account(RoleConstant.MANAGER, true, true, NOW_UTC);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of());

        SessionResponse session = serviceAt(NOW).login(login("right")); // now == locked_until: unlocked

        assertThat(session.getEmployee().getId()).isEqualTo(EMPLOYEE_ID);
        verify(accounts).recordSuccessfulLogin(ACCOUNT_ID, NOW_UTC);
    }

    @Test
    void oneSecondBeforeLockedUntilTheAccountIsStillLocked() {
        account(RoleConstant.MANAGER, true, true, NOW_UTC);

        assertThatThrownBy(() -> serviceAt(NOW.minusSeconds(1)).login(login("right")))
                .isInstanceOf(AccountLockedException.class);
    }

    @Test
    void rightPasswordOnADisabledAccountIsAccountDisabled() {
        account(RoleConstant.MANAGER, false, true, null);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOf(AccountDisabledException.class);

        verify(accounts, never()).recordSuccessfulLogin(anyLong(), any());
    }

    @Test
    void rightPasswordForAnInactiveEmployeeIsAccountDisabled() {
        account(RoleConstant.MANAGER, true, false, null);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOf(AccountDisabledException.class);
    }

    @Test
    void lockTakesPrecedenceOverDisabledWhenThePasswordIsRight() {
        account(RoleConstant.MANAGER, false, true, NOW_UTC.plusSeconds(30));

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOf(AccountLockedException.class);
    }

    @Test
    void wrongPasswordOnADisabledAccountIsGenericAndStillCounted() {
        account(RoleConstant.MANAGER, false, false, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW_UTC)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(1);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts).incrementFailedAttempts(ACCOUNT_ID, NOW_UTC);
    }
}
