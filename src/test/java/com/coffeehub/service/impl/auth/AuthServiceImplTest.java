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
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.exception.AccountDisabledException;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.exception.InvalidCredentialsException;
import com.coffeehub.exception.InvalidCurrentPasswordException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.exception.BranchNotAllowedException;
import com.coffeehub.model.Business;
import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
import com.coffeehub.service.AuthService.IssuedSession;
import com.coffeehub.vo.auth.ChangePasswordRequest;
import com.coffeehub.vo.auth.LoginRequest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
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
    private static final String DUMMY = "dummy-hash";
    private static final String HASH = "real-hash";
    private static final long ACCOUNT_ID = 5L;
    private static final long EMPLOYEE_ID = 12L;
    private static final long BUSINESS_ID = 3L;

    @Mock
    private UserAccountRepository accounts;
    @Mock
    private BranchRepository branches;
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
        when(tokens.issue(anyLong(), anyLong(), any(), any(), any())).thenReturn("signed-token");
    }

    private AuthServiceImpl serviceAt(Instant now) {
        return new AuthServiceImpl(accounts, branches, encoder, tokens, properties, Clock.fixed(now, ZoneOffset.UTC));
    }

    private UserAccount account(EmployeeRole role, boolean enabled, boolean employeeActive, Instant lockedUntil) {
        Business business = new Business("Demo Coffee Co.");
        ReflectionTestUtils.setField(business, "id", BUSINESS_ID);
        Employee employee = new Employee(business, "Sokha Chan", "sokha@example.test", null, role, employeeActive);
        ReflectionTestUtils.setField(employee, "id", EMPLOYEE_ID);
        UserAccount account = new UserAccount(employee, HASH, enabled, NOW.minusSeconds(86400));
        ReflectionTestUtils.setField(account, "id", ACCOUNT_ID);
        ReflectionTestUtils.setField(account, "lockedUntil", lockedUntil);
        when(accounts.findForLogin("sokha@example.test")).thenReturn(Optional.of(account));
        return account;
    }

    private static LoginRequest login(String password) {
        return new LoginRequest("  sokha@example.test ", password);
    }

    // --- login: success and branches ---------------------------------------------------------------

    @Test
    void successfulLoginWithOneBranchSelectsItAndIssuesAToken() {
        account(EmployeeRole.CASHIER, true, true, null);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.token()).isEqualTo("signed-token");
        assertThat(issued.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(12)));
        assertThat(issued.session().employee().id()).isEqualTo(EMPLOYEE_ID);
        assertThat(issued.session().employee().fullName()).isEqualTo("Sokha Chan");
        assertThat(issued.session().employee().role()).isEqualTo(EmployeeRole.CASHIER);
        assertThat(issued.session().business().id()).isEqualTo(BUSINESS_ID);
        assertThat(issued.session().branches()).containsExactly(new BranchSummary(7L, "BR007", "Riverside"));
        assertThat(issued.session().currentBranch()).isEqualTo(new BranchSummary(7L, "BR007", "Riverside"));
        verify(accounts).recordSuccessfulLogin(ACCOUNT_ID, NOW);
        verify(tokens).issue(ACCOUNT_ID, EMPLOYEE_ID, 7L, NOW, NOW.plus(Duration.ofHours(12)));
    }

    @Test
    void loginWithSeveralBranchesLeavesTheCurrentBranchUnset() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside"), new BranchSummary(8L, "BR008", "Toul Kork")));

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.session().branches()).hasSize(2);
        assertThat(issued.session().currentBranch()).isNull();
        verify(tokens).issue(eq(ACCOUNT_ID), eq(EMPLOYEE_ID), isNull(), eq(NOW), any());
    }

    @Test
    void loginWithNoBranchesStillSucceeds() {
        account(EmployeeRole.CASHIER, true, true, null);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of());

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.session().branches()).isEmpty();
        assertThat(issued.session().currentBranch()).isNull();
    }

    @Test
    void ownerGetsEveryActiveBranchOfTheBusinessAndNeverTheAssignmentQuery() {
        account(EmployeeRole.OWNER, true, true, null);
        when(branches.findActiveByBusiness(BUSINESS_ID))
                .thenReturn(List.of(new BranchSummary(1L, "BR001", "A"), new BranchSummary(2L, "BR002", "B")));

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.session().branches()).hasSize(2);
        verify(branches, never()).findActiveAssigned(anyLong(), anyLong());
    }

    @Test
    void nonOwnersNeverUseTheOwnerQuery() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of());

        serviceAt(NOW).login(login("right"));

        verify(branches, never()).findActiveByBusiness(anyLong());
    }

    // --- login: failures ------------------------------------------------------------------------

    @Test
    void unknownEmailStillRunsBcryptAgainstTheDummyHashAndGivesTheGenericError() {
        when(accounts.findForLogin("sokha@example.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt(NOW).login(login("whatever")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(encoder).matches("whatever", DUMMY);
        verify(accounts, never()).incrementFailedAttempts(anyLong(), any());
        verify(accounts, never()).lock(anyLong(), any(), any());
    }

    @Test
    void wrongPasswordIsCountedButDoesNotLockBeforeTheFifthFailure() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(4);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts).incrementFailedAttempts(ACCOUNT_ID, NOW);
        verify(accounts, never()).lock(anyLong(), any(), any());
        verify(accounts, never()).recordSuccessfulLogin(anyLong(), any());
    }

    @Test
    void theFifthWrongPasswordLocksTheAccountForFifteenMinutes() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(5);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts).lock(ACCOUNT_ID, NOW.plus(Duration.ofMinutes(15)), NOW);
    }

    @Test
    void aConcurrentLockMeansNothingIsCountedOrExtended() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(0);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts, never()).lock(anyLong(), any(), any());
    }

    @Test
    void wrongPasswordWhileLockedGivesTheGenericErrorAndNeitherCountsNorExtends() {
        account(EmployeeRole.MANAGER, true, true, NOW.plusSeconds(60));

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts, never()).incrementFailedAttempts(anyLong(), any());
        verify(accounts, never()).lock(anyLong(), any(), any());
    }

    @Test
    void rightPasswordWhileLockedIsRefusedWithTheLockEndAndNothingIsReset() {
        Instant lockedUntil = NOW.plusSeconds(1);
        account(EmployeeRole.MANAGER, true, true, lockedUntil);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOfSatisfying(AccountLockedException.class,
                        ex -> assertThat(ex.getLockedUntil()).isEqualTo(lockedUntil));

        verify(accounts, never()).recordSuccessfulLogin(anyLong(), any());
        verify(tokens, never()).issue(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void theLockEndsExactlyAtLockedUntil() {
        Instant lockedUntil = NOW;
        account(EmployeeRole.MANAGER, true, true, lockedUntil);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of());

        IssuedSession issued = serviceAt(lockedUntil).login(login("right")); // now == locked_until: unlocked

        assertThat(issued.token()).isEqualTo("signed-token");
        verify(accounts).recordSuccessfulLogin(ACCOUNT_ID, lockedUntil);
    }

    @Test
    void oneSecondBeforeLockedUntilTheAccountIsStillLocked() {
        account(EmployeeRole.MANAGER, true, true, NOW);

        assertThatThrownBy(() -> serviceAt(NOW.minusSeconds(1)).login(login("right")))
                .isInstanceOf(AccountLockedException.class);
    }

    @Test
    void rightPasswordOnADisabledAccountIsAccountDisabled() {
        account(EmployeeRole.MANAGER, false, true, null);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOf(AccountDisabledException.class);

        verify(accounts, never()).recordSuccessfulLogin(anyLong(), any());
    }

    @Test
    void rightPasswordForAnInactiveEmployeeIsAccountDisabled() {
        account(EmployeeRole.MANAGER, true, false, null);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOf(AccountDisabledException.class);
    }

    @Test
    void lockTakesPrecedenceOverDisabledWhenThePasswordIsRight() {
        account(EmployeeRole.MANAGER, false, true, NOW.plusSeconds(30));

        assertThatThrownBy(() -> serviceAt(NOW).login(login("right")))
                .isInstanceOf(AccountLockedException.class);
    }

    @Test
    void wrongPasswordOnADisabledAccountIsGenericAndStillCounted() {
        account(EmployeeRole.MANAGER, false, false, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(1);

        assertThatThrownBy(() -> serviceAt(NOW).login(login("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(accounts).incrementFailedAttempts(ACCOUNT_ID, NOW);
    }

    // --- /me and branch switching -----------------------------------------------------------------

    private AuthenticatedUser user(EmployeeRole role, Long branchId) {
        return new AuthenticatedUser(ACCOUNT_ID, EMPLOYEE_ID, BUSINESS_ID, "Demo Coffee Co.", "Sokha Chan",
                "sokha@example.test", null, role, branchId, NOW.plus(Duration.ofHours(3)), false);
    }

    @Test
    void currentSessionKeepsTheTokenBranchWhileItIsStillAllowed() {
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside"), new BranchSummary(8L, "BR008", "Toul Kork")));

        var session = serviceAt(NOW).currentSession(user(EmployeeRole.MANAGER, 8L));

        assertThat(session.currentBranch()).isEqualTo(new BranchSummary(8L, "BR008", "Toul Kork"));
        assertThat(session.employee().email()).isEqualTo("sokha@example.test");
    }

    @Test
    void currentSessionDropsABranchThatIsNoLongerAllowed() {
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));

        var session = serviceAt(NOW).currentSession(user(EmployeeRole.MANAGER, 8L));

        assertThat(session.currentBranch()).isNull();
        assertThat(session.branches()).hasSize(1);
    }

    @Test
    void currentSessionWithoutABranchClaimHasNoCurrentBranch() {
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));

        assertThat(serviceAt(NOW).currentSession(user(EmployeeRole.MANAGER, null)).currentBranch()).isNull();
    }

    @Test
    void switchingToAnAssignedBranchReissuesTheTokenWithTheSameExpiry() {
        AuthenticatedUser user = user(EmployeeRole.MANAGER, null);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside"), new BranchSummary(8L, "BR008", "Toul Kork")));

        IssuedSession issued = serviceAt(NOW).switchBranch(user, 8L);

        assertThat(issued.session().currentBranch()).isEqualTo(new BranchSummary(8L, "BR008", "Toul Kork"));
        assertThat(issued.expiresAt()).isEqualTo(user.tokenExpiresAt());
        verify(tokens).issue(ACCOUNT_ID, EMPLOYEE_ID, 8L, NOW, user.tokenExpiresAt());
    }

    @Test
    void switchingToABranchThatIsNotAllowedIsRefused() {
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));

        assertThatThrownBy(() -> serviceAt(NOW).switchBranch(user(EmployeeRole.CASHIER, null), 99L))
                .isInstanceOf(BranchNotAllowedException.class);

        verify(tokens, never()).issue(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void anOwnerMayOnlyPickBranchesOfTheirOwnBusiness() {
        when(branches.findActiveByBusiness(BUSINESS_ID)).thenReturn(List.of(new BranchSummary(1L, "BR001", "Mine")));

        IssuedSession ok = serviceAt(NOW).switchBranch(user(EmployeeRole.OWNER, null), 1L);
        assertThat(ok.session().currentBranch().id()).isEqualTo(1L);

        // a branch of another business is not in the business-scoped list: same refusal as any other
        assertThatThrownBy(() -> serviceAt(NOW).switchBranch(user(EmployeeRole.OWNER, null), 500L))
                .isInstanceOf(BranchNotAllowedException.class);
        verify(branches, never()).findActiveAssigned(anyLong(), anyLong());
    }

    // --- login: pending password change ---------------------------------------------------------

    @Test
    void loginReportsAPendingPasswordChangeAndStillSelectsTheOnlyBranch() {
        UserAccount account = account(EmployeeRole.CASHIER, true, true, null);
        account.setMustChangePassword(true);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));

        IssuedSession issued = serviceAt(NOW).login(login("right"));

        assertThat(issued.session().passwordChangeRequired()).isTrue();
        assertThat(issued.session().currentBranch()).isEqualTo(new BranchSummary(7L, "BR007", "Riverside"));
    }

    @Test
    void currentSessionReportsThePrincipalsFlag() {
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of());
        AuthenticatedUser pending = new AuthenticatedUser(ACCOUNT_ID, EMPLOYEE_ID, BUSINESS_ID, "Demo Coffee Co.",
                "Sokha Chan", "sokha@example.test", null, EmployeeRole.CASHIER, null, NOW.plusSeconds(60), true);

        assertThat(serviceAt(NOW).currentSession(pending).passwordChangeRequired()).isTrue();
    }

    // --- changePassword -------------------------------------------------------------------------

    private static ChangePasswordRequest change(String current, String next) {
        return new ChangePasswordRequest(current, next);
    }

    private UserAccount accountForChange(boolean mustChange, Instant lockedUntil) {
        UserAccount account = account(EmployeeRole.CASHIER, true, true, lockedUntil);
        account.setMustChangePassword(mustChange);
        account.setFailedLoginAttempts(2);
        when(accounts.findForSession(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(encoder.encode("brand new password")).thenReturn("new-hash");
        return account;
    }

    @Test
    void changingThePasswordStoresTheHashBumpsTheTimestampAndClearsThePendingFlag() {
        UserAccount account = accountForChange(true, null);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));
        AuthenticatedUser user = user(EmployeeRole.CASHIER, 7L);

        IssuedSession issued = serviceAt(NOW).changePassword(user, change("right", "brand new password"));

        assertThat(account.getPasswordHash()).isEqualTo("new-hash");
        assertThat(account.getPasswordChangedAt()).isEqualTo(NOW);
        assertThat(account.isMustChangePassword()).isFalse();
        assertThat(account.getFailedLoginAttempts()).isZero();
        assertThat(issued.session().passwordChangeRequired()).isFalse();
        assertThat(issued.session().currentBranch()).isEqualTo(new BranchSummary(7L, "BR007", "Riverside"));
        assertThat(issued.expiresAt()).isEqualTo(user.tokenExpiresAt()); // same exp
        // iat = now (the same second as password_changed_at), so the new token is not "older than the change"
        verify(tokens).issue(ACCOUNT_ID, EMPLOYEE_ID, 7L, NOW, user.tokenExpiresAt());
        assertThat(issued.token()).isEqualTo("signed-token");
    }

    @Test
    void theReissuedTokenDropsABranchThatIsNoLongerAllowed() {
        accountForChange(false, null);
        when(branches.findActiveAssigned(EMPLOYEE_ID, BUSINESS_ID)).thenReturn(List.of());

        IssuedSession issued = serviceAt(NOW).changePassword(user(EmployeeRole.CASHIER, 7L),
                change("right", "brand new password"));

        assertThat(issued.session().currentBranch()).isNull();
        verify(tokens).issue(eq(ACCOUNT_ID), eq(EMPLOYEE_ID), isNull(), eq(NOW), any());
    }

    @Test
    void aWrongCurrentPasswordIsRefusedAndCountedLikeALoginFailure() {
        UserAccount account = accountForChange(true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(3);

        assertThatThrownBy(() -> serviceAt(NOW).changePassword(user(EmployeeRole.CASHIER, null),
                change("wrong", "brand new password")))
                .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(accounts).incrementFailedAttempts(ACCOUNT_ID, NOW);
        verify(accounts, never()).lock(anyLong(), any(), any());
        assertThat(account.getPasswordHash()).isEqualTo(HASH);
        assertThat(account.isMustChangePassword()).isTrue();
        verify(tokens, never()).issue(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void theWrongPasswordThatReachesTheLimitLocksAndAnswersAccountLocked() {
        accountForChange(false, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(5);

        assertThatThrownBy(() -> serviceAt(NOW).changePassword(user(EmployeeRole.CASHIER, null),
                change("wrong", "brand new password")))
                .isInstanceOfSatisfying(AccountLockedException.class,
                        ex -> assertThat(ex.getLockedUntil()).isEqualTo(NOW.plus(Duration.ofMinutes(15))));

        verify(accounts).lock(ACCOUNT_ID, NOW.plus(Duration.ofMinutes(15)), NOW);
    }

    @Test
    void aConcurrentLockDuringTheAttemptIsReportedAsLocked() {
        accountForChange(false, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(0);
        when(accounts.findLockedUntil(ACCOUNT_ID)).thenReturn(NOW.plusSeconds(600));

        assertThatThrownBy(() -> serviceAt(NOW).changePassword(user(EmployeeRole.CASHIER, null),
                change("wrong", "brand new password")))
                .isInstanceOfSatisfying(AccountLockedException.class,
                        ex -> assertThat(ex.getLockedUntil()).isEqualTo(NOW.plusSeconds(600)));
        verify(accounts, never()).lock(anyLong(), any(), any());
    }

    @Test
    void anAlreadyLockedAccountIsRefusedEvenWithTheRightPasswordAndNothingIsCounted() {
        Instant until = NOW.plusSeconds(120);
        UserAccount account = accountForChange(true, until);

        assertThatThrownBy(() -> serviceAt(NOW).changePassword(user(EmployeeRole.CASHIER, null),
                change("right", "brand new password")))
                .isInstanceOfSatisfying(AccountLockedException.class,
                        ex -> assertThat(ex.getLockedUntil()).isEqualTo(until));

        verify(accounts, never()).incrementFailedAttempts(anyLong(), any());
        assertThat(account.getPasswordHash()).isEqualTo(HASH);
        assertThat(account.isMustChangePassword()).isTrue();
    }

    @Test
    void aNewPasswordEqualToTheCurrentOneIsAFieldErrorOnNewPasswordAndCountsForNothing() {
        accountForChange(false, null);

        assertThatThrownBy(() -> serviceAt(NOW).changePassword(user(EmployeeRole.CASHIER, null),
                change("same password", "same password")))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getIssues()).extracting("field").containsExactly("newPassword"));

        verify(accounts, never()).incrementFailedAttempts(anyLong(), any());
        verify(encoder, never()).matches(eq("same password"), any());
    }

    // --- passwords longer than BCrypt's 72 bytes -------------------------------------------------

    private static final String LONG = "a".repeat(73);

    @Test
    void aPasswordOver72BytesIsAWrongPasswordAtLoginAndIsCountedWithoutTouchingBcryptWithIt() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(1);

        assertThatThrownBy(() -> serviceAt(NOW).login(login(LONG))).isInstanceOf(InvalidCredentialsException.class);

        verify(accounts).incrementFailedAttempts(ACCOUNT_ID, NOW);
        verify(encoder, never()).matches(eq(LONG), any());
    }

    @Test
    void aMultiByteLoginPasswordIsMeasuredInBytes() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(1);
        String khmer73Bytes = "\u1780".repeat(24) + "a"; // 24 x 3 bytes + 1

        assertThatThrownBy(() -> serviceAt(NOW).login(login(khmer73Bytes)))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(encoder, never()).matches(eq(khmer73Bytes), any());
    }

    @Test
    void aPasswordOf72BytesIsStillChecked() {
        account(EmployeeRole.MANAGER, true, true, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(1);
        String exactly72 = "a".repeat(72);

        assertThatThrownBy(() -> serviceAt(NOW).login(login(exactly72))).isInstanceOf(InvalidCredentialsException.class);
        verify(encoder).matches(exactly72, HASH);
    }

    @Test
    void aLongPasswordForAnUnknownEmailIsTheGenericErrorNotAnException() {
        when(accounts.findForLogin("sokha@example.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt(NOW).login(login(LONG))).isInstanceOf(InvalidCredentialsException.class);
        verify(encoder, never()).matches(eq(LONG), any());
    }

    @Test
    void aCurrentPasswordOver72BytesIsInvalidCurrentPasswordAndCounted() {
        accountForChange(false, null);
        when(accounts.incrementFailedAttempts(ACCOUNT_ID, NOW)).thenReturn(1);
        when(accounts.findFailedAttempts(ACCOUNT_ID)).thenReturn(1);

        assertThatThrownBy(() -> serviceAt(NOW).changePassword(user(EmployeeRole.CASHIER, null),
                change(LONG, "brand new password")))
                .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(accounts).incrementFailedAttempts(ACCOUNT_ID, NOW);
        verify(encoder, never()).matches(eq(LONG), any());
    }
}
