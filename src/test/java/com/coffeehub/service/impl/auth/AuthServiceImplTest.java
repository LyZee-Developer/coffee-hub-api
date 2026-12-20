package com.coffeehub.service.impl.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.config.AuthProperties;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.exception.AccountDisabledException;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.exception.InvalidCredentialsException;
import com.coffeehub.exception.BranchNotAllowedException;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
import com.coffeehub.service.AuthService.IssuedSession;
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
    @Mock
    private SessionTokenService tokens;

    private final AuthProperties properties =
            new AuthProperties("unused", true, Duration.ofHours(12), 5, Duration.ofMinutes(15));

    @BeforeEach
    void stubEncoder() {
        when(encoder.encode(any())).thenReturn(DUMMY);
        when(encoder.matches("right", HASH)).thenReturn(true);
        when(encoder.matches("wrong", HASH)).thenReturn(false);
        when(tokens.issue(anyLong(), anyLong(), any(), any(), any(), any())).thenReturn("signed-token");
        BusinessSettings settings = new BusinessSettings();
        ReflectionTestUtils.setField(settings, "name", "ហាងកាហ្វេ");
        ReflectionTestUtils.setField(settings, "nameEn", "Coffee Hub");
        when(businessSettings.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.of(settings));
    }

    private AuthServiceImpl serviceAt(Instant now) {
        return new AuthServiceImpl(accounts, branches, businessSettings, encoder, tokens, properties, Clock.fixed(now, ZoneOffset.UTC));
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
        return new LoginRequest("  sokha ", password);
    }

    // --- login: success and branches ---------------------------------------------------------------

    @Test
    void successfulLoginWithOneBranchSelectsItAndIssuesAToken() {
        account(RoleConstant.CASHIER, true, true, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of(RIVERSIDE));

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.token()).isEqualTo("signed-token");
        assertThat(issued.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(12)));
        assertThat(issued.session().getEmployee().getId()).isEqualTo(EMPLOYEE_ID);
        assertThat(issued.session().getEmployee().getEmployeeCode()).isEqualTo("EMP012");
        assertThat(issued.session().getEmployee().getFullName()).isEqualTo("សុខា");
        assertThat(issued.session().getEmployee().getFullNameEn()).isEqualTo("Sokha");
        assertThat(issued.session().getEmployee().getUsername()).isEqualTo("sokha");
        assertThat(issued.session().getEmployee().getRole().getCode()).isEqualTo(RoleConstant.CASHIER);
        assertThat(issued.session().getBusiness().getName()).isEqualTo("ហាងកាហ្វេ");
        assertThat(issued.session().getBusiness().getNameEn()).isEqualTo("Coffee Hub");
        assertThat(issued.session().getBranches()).containsExactly(RIVERSIDE);
        assertThat(issued.session().getCurrentBranch()).isEqualTo(RIVERSIDE);
        verify(accounts).recordSuccessfulLogin(ACCOUNT_ID, NOW_UTC);
        verify(tokens).issue(ACCOUNT_ID, EMPLOYEE_ID, "CASHIER", 7L, NOW, NOW.plus(Duration.ofHours(12)));
    }

    @Test
    void loginWithSeveralBranchesLeavesTheCurrentBranchUnset() {
        account(RoleConstant.MANAGER, true, true, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID))
                .thenReturn(List.of(RIVERSIDE, TOUL_KORK));

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.session().getBranches()).hasSize(2);
        assertThat(issued.session().getCurrentBranch()).isNull();
        verify(tokens).issue(eq(ACCOUNT_ID), eq(EMPLOYEE_ID), eq("MANAGER"), isNull(), eq(NOW), any());
    }

    @Test
    void loginWithNoBranchesStillSucceeds() {
        account(RoleConstant.CASHIER, true, true, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of());

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.session().getBranches()).isEmpty();
        assertThat(issued.session().getCurrentBranch()).isNull();
    }

    @Test
    void ownerGetsEveryActiveBranchAndNeverTheAssignmentQuery() {
        account(RoleConstant.OWNER, true, true, null);
        when(branches.findAllActive())
                .thenReturn(List.of(new BranchSummary(1L, "DT-01", "ក", null), new BranchSummary(2L, "RS-01", "ខ", null)));

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.session().getBranches()).hasSize(2);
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
        verify(tokens, never()).issue(anyLong(), anyLong(), any(), any(), any(), any());
    }

    @Test
    void theLockEndsExactlyAtLockedUntil() {
        account(RoleConstant.MANAGER, true, true, NOW_UTC);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of());

        IssuedSession issued = serviceAt(NOW).login(login("right")); // now == locked_until: unlocked

        assertThat(issued.token()).isEqualTo("signed-token");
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

    // --- /me and branch switching -----------------------------------------------------------------

    private AuthenticatedUser user(String roleCode, Long branchId) {
        EmployeeSummary employee = new EmployeeSummary(EMPLOYEE_ID, "EMP012", "សុខា", "Sokha", "sokha",
                new RoleSummary(2L, roleCode, "តួនាទី", null));
        return new AuthenticatedUser(ACCOUNT_ID, employee, branchId, NOW.plus(Duration.ofHours(3)));
    }

    @Test
    void currentSessionKeepsTheTokenBranchWhileItIsStillAllowed() {
        when(branches.findActiveAssignedTo(EMPLOYEE_ID))
                .thenReturn(List.of(RIVERSIDE, TOUL_KORK));

        var session = serviceAt(NOW).currentSession(user(RoleConstant.MANAGER, 8L));

        assertThat(session.getCurrentBranch()).isEqualTo(TOUL_KORK);
        assertThat(session.getEmployee().getUsername()).isEqualTo("sokha");
        assertThat(session.getBusiness().getName()).isEqualTo("ហាងកាហ្វេ");
    }

    @Test
    void currentSessionDropsABranchThatIsNoLongerAllowed() {
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of(RIVERSIDE));

        var session = serviceAt(NOW).currentSession(user(RoleConstant.MANAGER, 8L));

        assertThat(session.getCurrentBranch()).isNull();
        assertThat(session.getBranches()).hasSize(1);
    }

    @Test
    void currentSessionWithoutABranchClaimHasNoCurrentBranch() {
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of(RIVERSIDE));

        assertThat(serviceAt(NOW).currentSession(user(RoleConstant.MANAGER, null)).getCurrentBranch()).isNull();
    }

    @Test
    void switchingToAnAssignedBranchReissuesTheTokenWithTheSameExpiry() {
        AuthenticatedUser user = user(RoleConstant.MANAGER, null);
        when(branches.findActiveAssignedTo(EMPLOYEE_ID))
                .thenReturn(List.of(RIVERSIDE, TOUL_KORK));

        IssuedSession issued = serviceAt(NOW).switchBranch(user, 8L);

        assertThat(issued.session().getCurrentBranch()).isEqualTo(TOUL_KORK);
        assertThat(issued.expiresAt()).isEqualTo(user.tokenExpiresAt());
        verify(tokens).issue(ACCOUNT_ID, EMPLOYEE_ID, "MANAGER", 8L, NOW, user.tokenExpiresAt());
    }

    @Test
    void switchingToABranchThatIsNotAllowedIsRefused() {
        when(branches.findActiveAssignedTo(EMPLOYEE_ID)).thenReturn(List.of(RIVERSIDE));

        assertThatThrownBy(() -> serviceAt(NOW).switchBranch(user(RoleConstant.CASHIER, null), 99L))
                .isInstanceOf(BranchNotAllowedException.class);

        verify(tokens, never()).issue(anyLong(), anyLong(), any(), any(), any(), any());
    }

    @Test
    void anOwnerMayPickAnyActiveBranchButNotAnUnknownOne() {
        when(branches.findAllActive()).thenReturn(List.of(new BranchSummary(1L, "DT-01", "ផ្សារថ្មី", "Downtown")));

        IssuedSession ok = serviceAt(NOW).switchBranch(user(RoleConstant.OWNER, null), 1L);
        assertThat(ok.session().getCurrentBranch().getId()).isEqualTo(1L);

        // an unknown or inactive branch is not in the owner's list: same refusal as any other
        assertThatThrownBy(() -> serviceAt(NOW).switchBranch(user(RoleConstant.OWNER, null), 500L))
                .isInstanceOf(BranchNotAllowedException.class);
        verify(branches, never()).findActiveAssignedTo(anyLong());
    }
}
