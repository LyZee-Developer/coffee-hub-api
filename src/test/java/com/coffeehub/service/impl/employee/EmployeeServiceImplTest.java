package com.coffeehub.service.impl.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.exception.EmailTakenException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.SelfChangeNotAllowedException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Business;
import com.coffeehub.model.Employee;
import com.coffeehub.model.EmployeeBranch;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BusinessRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.EmployeeBranchRepository;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.view.EmployeeRow;
import com.coffeehub.view.EmployeeBranchRow;
import com.coffeehub.vo.employee.EmployeeRequest;
import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-13T08:30:00Z");
    private static final long BUSINESS = 3L;
    private static final long OWNER_ID = 10L;

    @Mock
    private EmployeeRepository employees;
    @Mock
    private UserAccountRepository accounts;
    @Mock
    private BranchRepository branches;
    @Mock
    private EmployeeBranchRepository employeeBranches;
    @Mock
    private BusinessRepository businesses;
    @Mock
    private PasswordEncoder encoder;

    private EmployeeServiceImpl service;
    private final Business business = new Business("Demo Coffee Co.");
    private final AuthenticatedUser actor = new AuthenticatedUser(1L, OWNER_ID, BUSINESS, "Demo Coffee Co.", "Owner",
            "owner@example.test", null, EmployeeRole.OWNER, null, NOW.plusSeconds(3600), false);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(business, "id", BUSINESS);
        service = new EmployeeServiceImpl(employees, accounts, branches, employeeBranches, businesses, encoder,
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(encoder.encode(any())).thenReturn("hashed");
        when(businesses.getReferenceById(BUSINESS)).thenReturn(business);
        when(employeeBranches.findBranchRows(anyCollection())).thenReturn(List.of());
    }

    private Employee employee(long id, EmployeeRole role, boolean active) {
        Employee e = new Employee(business, "Dara Kim", "dara@example.com", null, role, active);
        ReflectionTestUtils.setField(e, "id", id);
        ReflectionTestUtils.setField(e, "createdAt", NOW.minusSeconds(100));
        ReflectionTestUtils.setField(e, "updatedAt", NOW.minusSeconds(100));
        when(employees.findByIdAndBusinessId(id, BUSINESS)).thenReturn(Optional.of(e));
        return e;
    }

    private UserAccount account(Employee e, boolean enabled) {
        UserAccount a = new UserAccount(e, "old-hash", enabled, NOW.minusSeconds(5000));
        ReflectionTestUtils.setField(a, "id", e.getId() + 1000);
        when(accounts.findByEmployeeId(e.getId())).thenReturn(Optional.of(a));
        return a;
    }

    private static EmployeeRequestFilter filter() {
        return new EmployeeRequestFilter(null, null, null, null, null, null, null);
    }

    // --- list / get -----------------------------------------------------------------------------

    @Test
    void listUsesOneBranchesQueryForThePageAndDerivesLockedFromTheClock() {
        Instant future = NOW.plusSeconds(60);
        EmployeeRow a = new EmployeeRow(21L, "Ana", "ana@x.co", null, EmployeeRole.CASHIER, true, NOW, NOW, true,
                future, true, null);
        EmployeeRow b = new EmployeeRow(22L, "Bob", "bob@x.co", "012", EmployeeRole.MANAGER, false, NOW, NOW, false,
                NOW, false, NOW.minusSeconds(9)); // lock ended exactly now: not locked
        EmployeeRow owner = new EmployeeRow(10L, "Own", "o@x.co", null, EmployeeRole.OWNER, true, NOW, NOW, true,
                null, false, null);
        when(employees.search(eq(BUSINESS), any()))
                .thenReturn(new PageImpl<>(List.of(a, b, owner), PageRequest.of(0, 20), 3));
        when(employeeBranches.findBranchRows(anyCollection())).thenReturn(List.of(
                new EmployeeBranchRow(21L, 7L, "BR007", "Riverside"), new EmployeeBranchRow(21L, 8L, "BR008", "Toul Kork"),
                new EmployeeBranchRow(22L, 7L, "BR007", "Riverside")));

        PageResponse<EmployeeResponse> page = service.findAll(actor, filter());

        verify(employeeBranches, times(1)).findBranchRows(List.of(21L, 22L, 10L));
        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalPages()).isEqualTo(1);
        EmployeeResponse first = page.content().get(0);
        assertThat(first.branches()).extracting(BranchSummary::name).containsExactly("Riverside", "Toul Kork");
        assertThat(first.login().locked()).isTrue();
        assertThat(first.login().lockedUntil()).isEqualTo(future);
        assertThat(first.login().passwordChangeRequired()).isTrue();
        EmployeeResponse second = page.content().get(1);
        assertThat(second.active()).isFalse();
        assertThat(second.login().enabled()).isFalse();
        assertThat(second.login().locked()).isFalse();
        assertThat(second.login().lockedUntil()).isNull();
        assertThat(second.login().lastLoginAt()).isEqualTo(NOW.minusSeconds(9));
        assertThat(page.content().get(2).branches()).isEmpty();
        verify(accounts, never()).findByEmployeeId(anyLong()); // no per-row account lookups
    }

    @Test
    void listIsScopedToTheSessionBusinessAndSkipsTheBranchesQueryOnAnEmptyPage() {
        when(employees.search(eq(BUSINESS), any())).thenReturn(new PageImpl<>(List.of(), PageRequest.of(5, 20), 3));

        PageResponse<EmployeeResponse> page = service.findAll(actor, filter());

        assertThat(page.content()).isEmpty();
        verify(employeeBranches, never()).findBranchRows(anyCollection());
    }

    @Test
    void getReturnsTheEmployeeWithItsAccountAndBranches() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        UserAccount a = account(e, true);
        a.setMustChangePassword(true);
        when(employeeBranches.findBranchRows(List.of(21L))).thenReturn(List.of(new EmployeeBranchRow(21L, 7L, "BR007", "Riverside")));

        EmployeeResponse response = service.findById(actor, 21L);

        assertThat(response.id()).isEqualTo(21L);
        assertThat(response.login().passwordChangeRequired()).isTrue();
        assertThat(response.branches()).containsExactly(new BranchSummary(7L, "BR007", "Riverside"));
    }

    @Test
    void anIdOfAnotherBusinessIsNotFound() {
        when(employees.findByIdAndBusinessId(99L, BUSINESS)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(actor, 99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.update(actor, 99L, update("MANAGER", List.of(7L), "a@b.co")))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.changeStatus(actor, 99L, new EmployeeRequest.ChangeStatus(false)))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.changeLoginStatus(actor, 99L, new EmployeeRequest.ChangeLoginStatus(false)))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.resetPassword(actor, 99L, new EmployeeRequest.PasswordReset("New-temp-456")))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.unlock(actor, 99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void responsesNeverCarryAPasswordOrHash() {
        for (Class<?> type : new Class<?>[] {EmployeeResponse.class, com.coffeehub.dto.EmployeeLoginResponse.class}) {
            for (RecordComponent component : type.getRecordComponents()) {
                assertThat(component.getName().toLowerCase()).doesNotContain("hash", "failed", "secret");
                assertThat(component.getName()).isNotEqualTo("password");
            }
        }
    }

    // --- create ---------------------------------------------------------------------------------

    private static EmployeeRequest.Create create(String role, List<Long> branchIds) {
        return new EmployeeRequest.Create("Dara Kim", "dara@example.com", null, EmployeeRole.valueOf(role), branchIds,
                "Temp-pass-123");
    }

    private void stubSave() {
        when(employees.save(any(Employee.class))).thenAnswer(call -> {
            Employee e = call.getArgument(0);
            ReflectionTestUtils.setField(e, "id", 21L);
            ReflectionTestUtils.setField(e, "createdAt", NOW);
            ReflectionTestUtils.setField(e, "updatedAt", NOW);
            return e;
        });
        when(accounts.save(any(UserAccount.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void createWritesEmployeeAccountAndBranchLinksInTheSessionBusiness() {
        stubSave();
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection()))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside"), new BranchSummary(8L, "BR008", "Toul Kork")));

        EmployeeResponse response = service.create(actor, create("CASHIER", List.of(8L, 7L, 7L)));

        ArgumentCaptor<Employee> employee = ArgumentCaptor.forClass(Employee.class);
        verify(employees).save(employee.capture());
        assertThat(employee.getValue().getBusiness().getId()).isEqualTo(BUSINESS);
        assertThat(employee.getValue().isActive()).isTrue();
        assertThat(employee.getValue().getRole()).isEqualTo(EmployeeRole.CASHIER);
        ArgumentCaptor<UserAccount> account = ArgumentCaptor.forClass(UserAccount.class);
        verify(accounts).save(account.capture());
        assertThat(account.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(account.getValue().isMustChangePassword()).isTrue();
        assertThat(account.getValue().isEnabled()).isTrue();
        assertThat(account.getValue().getPasswordChangedAt()).isEqualTo(NOW);
        verify(encoder).encode("Temp-pass-123");
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<EmployeeBranch>> links = ArgumentCaptor.forClass(Iterable.class);
        verify(employeeBranches).saveAll(links.capture());
        assertThat(links.getValue()).hasSize(2)
                .allSatisfy(link -> {
                    assertThat(link.getBusinessId()).isEqualTo(BUSINESS);
                    assertThat(link.getId().getEmployeeId()).isEqualTo(21L);
                });
        verify(branches).findActiveByBusinessAndIdIn(BUSINESS, Set.of(7L, 8L)); // duplicates ignored
        assertThat(response.active()).isTrue();
        assertThat(response.login().enabled()).isTrue();
        assertThat(response.login().passwordChangeRequired()).isTrue();
        assertThat(response.login().locked()).isFalse();
        assertThat(response.branches()).hasSize(2);
    }

    @Test
    void createRefusesTheOwnerRoleAsAFieldError() {
        assertThatThrownBy(() -> service.create(actor, create("OWNER", List.of(7L))))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getIssues()).extracting("field").contains("role"));
        verify(employees, never()).save(any());
    }

    @Test
    void createRefusesBranchesThatAreInactiveForeignOrUnknown() {
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection()))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside"))); // 8 is not returned

        assertThatThrownBy(() -> service.create(actor, create("MANAGER", List.of(7L, 8L))))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getIssues()).extracting("field").containsExactly("branchIds"));
        verify(employees, never()).save(any());
        verify(accounts, never()).save(any());
    }

    @Test
    void createRefusesAnEmptyBranchListWithoutQueryingTheDatabase() {
        assertThatThrownBy(() -> service.create(actor, create("MANAGER", List.of())))
                .isInstanceOf(ValidationFailedException.class);
        verify(branches, never()).findActiveByBusinessAndIdIn(anyLong(), anyCollection());
    }

    @Test
    void createWithATakenEmailIsEmailTakenAndWritesNothing() {
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection()))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));
        when(employees.existsByEmailIgnoringCase("dara@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(actor, create("CASHIER", List.of(7L))))
                .isInstanceOf(EmailTakenException.class);
        verify(employees, never()).save(any());
    }

    @Test
    void branchErrorsAreReportedBeforeTheEmailConflict() {
        when(employees.existsByEmailIgnoringCase(any())).thenReturn(true);
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(actor, create("CASHIER", List.of(7L))))
                .isInstanceOf(ValidationFailedException.class);
    }

    @Test
    void aUniqueViolationOnTheEmailIndexInARaceBecomesEmailTaken() {
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection()))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));
        when(employees.save(any(Employee.class))).thenThrow(new DataIntegrityViolationException("x",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"uk_employees_email_lower\"")));

        assertThatThrownBy(() -> service.create(actor, create("CASHIER", List.of(7L))))
                .isInstanceOf(EmailTakenException.class);
    }

    @Test
    void anotherIntegrityViolationIsNotMistakenForADuplicateEmail() {
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection()))
                .thenReturn(List.of(new BranchSummary(7L, "BR007", "Riverside")));
        when(employees.save(any(Employee.class))).thenThrow(
                new DataIntegrityViolationException("x", new RuntimeException("violates fk_employee_branches_branch")));

        assertThatThrownBy(() -> service.create(actor, create("CASHIER", List.of(7L))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // --- update ---------------------------------------------------------------------------------

    private static EmployeeRequest.Update update(String role, List<Long> branchIds, String email) {
        return new EmployeeRequest.Update("New Name", email, "012", EmployeeRole.valueOf(role), branchIds);
    }

    @Test
    void updateDiffsTheBranchesAndNeverTouchesUnchangedOnes() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        account(e, true);
        when(employeeBranches.findBranchIds(21L)).thenReturn(List.of(7L, 8L));
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection()))
                .thenReturn(List.of(new BranchSummary(9L, "BR009", "New")));

        service.update(actor, 21L, update("MANAGER", List.of(7L, 9L), "new@example.com"));

        verify(employeeBranches).deleteByEmployeeIdAndBranchIdIn(21L, Set.of(8L));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<EmployeeBranch>> added = ArgumentCaptor.forClass(Iterable.class);
        verify(employeeBranches).saveAll(added.capture());
        assertThat(added.getValue()).extracting(link -> link.getId().getBranchId()).containsExactly(9L);
        verify(branches).findActiveByBusinessAndIdIn(BUSINESS, Set.of(9L)); // only the new one must be active
        assertThat(e.getFullName()).isEqualTo("New Name");
        assertThat(e.getEmail()).isEqualTo("new@example.com");
        assertThat(e.getPhone()).isEqualTo("012");
        assertThat(e.getRole()).isEqualTo(EmployeeRole.MANAGER);
        verify(employees).saveAndFlush(e);
    }

    @Test
    void anAssignedBranchMayStayEvenIfItBecameInactive() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        account(e, true);
        when(employeeBranches.findBranchIds(21L)).thenReturn(List.of(7L));

        service.update(actor, 21L, update("CASHIER", List.of(7L), "dara@example.com"));

        verify(branches, never()).findActiveByBusinessAndIdIn(anyLong(), anyCollection());
        verify(employeeBranches, never()).deleteByEmployeeIdAndBranchIdIn(anyLong(), anyCollection());
        verify(employeeBranches, never()).saveAll(any());
    }

    @Test
    void aNewBranchThatIsInactiveOrForeignIsRefused() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        account(e, true);
        when(employeeBranches.findBranchIds(21L)).thenReturn(List.of(7L));
        when(branches.findActiveByBusinessAndIdIn(eq(BUSINESS), anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> service.update(actor, 21L, update("CASHIER", List.of(7L, 99L), "a@b.co")))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getIssues()).extracting("field").containsExactly("branchIds"));
        verify(employeeBranches, never()).deleteByEmployeeIdAndBranchIdIn(anyLong(), anyCollection());
    }

    @Test
    void anEditNeedsAtLeastOneBranchAndNotTheOwnerRoleForNormalEmployees() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        account(e, true);
        when(employeeBranches.findBranchIds(21L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.update(actor, 21L, update("CASHIER", List.of(), "a@b.co")))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getIssues()).extracting("field").contains("branchIds"));
        assertThatThrownBy(() -> service.update(actor, 21L, update("OWNER", List.of(7L), "a@b.co")))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getIssues()).extracting("field").contains("role"));
    }

    @Test
    void anotherEmployeesEmailIsEmailTakenButKeepingYourOwnIsFine() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        account(e, true);
        when(employeeBranches.findBranchIds(21L)).thenReturn(List.of(7L));
        when(employees.existsByEmailIgnoringCaseAndIdNot("taken@example.com", 21L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(actor, 21L, update("CASHIER", List.of(7L), "taken@example.com")))
                .isInstanceOf(EmailTakenException.class);
        // the uniqueness check excludes the record itself, so DARA@Example.com (own email, other case) passes
        service.update(actor, 21L, update("CASHIER", List.of(7L), "DARA@Example.com"));
        verify(employees).existsByEmailIgnoringCaseAndIdNot("DARA@Example.com", 21L);
        assertThat(e.getEmail()).isEqualTo("DARA@Example.com");
    }

    @Test
    void aRaceOnTheEmailIndexDuringAnEditIsEmailTaken() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        account(e, true);
        when(employeeBranches.findBranchIds(21L)).thenReturn(List.of(7L));
        when(employees.saveAndFlush(e)).thenThrow(new DataIntegrityViolationException("x",
                new RuntimeException("duplicate key ... \"uk_employees_email_lower\"")));

        assertThatThrownBy(() -> service.update(actor, 21L, update("CASHIER", List.of(7L), "x@y.co")))
                .isInstanceOf(EmailTakenException.class);
    }

    @Test
    void inactiveAndDisabledEmployeesCanStillBeEdited() {
        Employee e = employee(21, EmployeeRole.MANAGER, false);
        account(e, false);
        when(employeeBranches.findBranchIds(21L)).thenReturn(List.of(7L));

        EmployeeResponse response = service.update(actor, 21L, update("CASHIER", List.of(7L), "a@b.co"));

        assertThat(response.active()).isFalse();
        assertThat(response.login().enabled()).isFalse();
        assertThat(response.role()).isEqualTo(EmployeeRole.CASHIER);
    }

    @Test
    void anOwnerRecordTakesNameEmailAndPhoneButNoRoleOrBranchChange() {
        Employee owner = employee(OWNER_ID, EmployeeRole.OWNER, true);
        account(owner, true);

        service.update(actor, OWNER_ID, update("OWNER", List.of(), "new-owner@example.com"));

        assertThat(owner.getEmail()).isEqualTo("new-owner@example.com");
        assertThat(owner.getRole()).isEqualTo(EmployeeRole.OWNER);
        verify(employeeBranches, never()).findBranchIds(anyLong());
        verify(employeeBranches, never()).saveAll(any());
        verify(employeeBranches, never()).deleteByEmployeeIdAndBranchIdIn(anyLong(), anyCollection());

        assertThatThrownBy(() -> service.update(actor, OWNER_ID, update("MANAGER", List.of(), "a@b.co")))
                .isInstanceOf(SelfChangeNotAllowedException.class);
        assertThatThrownBy(() -> service.update(actor, OWNER_ID, update("OWNER", List.of(7L), "a@b.co")))
                .isInstanceOf(SelfChangeNotAllowedException.class);
    }

    // --- status / login status / reset / unlock ---------------------------------------------------

    @Test
    void deactivateAndReactivate() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        account(e, true);

        assertThat(service.changeStatus(actor, 21L, new EmployeeRequest.ChangeStatus(false)).active()).isFalse();
        assertThat(e.isActive()).isFalse();
        assertThat(service.changeStatus(actor, 21L, new EmployeeRequest.ChangeStatus(false)).active()).isFalse(); // idempotent
        assertThat(service.changeStatus(actor, 21L, new EmployeeRequest.ChangeStatus(true)).active()).isTrue();
    }

    @Test
    void anEmployeeWithoutBranchesCanBeReactivated() {
        Employee e = employee(21, EmployeeRole.CASHIER, false);
        account(e, true);

        assertThat(service.changeStatus(actor, 21L, new EmployeeRequest.ChangeStatus(true)).branches()).isEmpty();
        assertThat(e.isActive()).isTrue();
    }

    @Test
    void disableAndEnableTheLoginWithoutTouchingActiveOrTheLock() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        UserAccount a = account(e, true);
        a.setLockedUntil(NOW.plusSeconds(60));

        EmployeeResponse off = service.changeLoginStatus(actor, 21L, new EmployeeRequest.ChangeLoginStatus(false));
        assertThat(off.login().enabled()).isFalse();
        assertThat(off.active()).isTrue();
        assertThat(a.getLockedUntil()).isEqualTo(NOW.plusSeconds(60));
        assertThat(service.changeLoginStatus(actor, 21L, new EmployeeRequest.ChangeLoginStatus(true))
                .login().enabled()).isTrue();
        assertThat(a.getPasswordChangedAt()).isEqualTo(NOW.minusSeconds(5000)); // no session-ending bump
    }

    @Test
    void ownerRecordsAndTheCallersOwnRecordAreRefusedEvenForNoOpChanges() {
        Employee owner = employee(OWNER_ID, EmployeeRole.OWNER, true);
        account(owner, true);
        Employee otherOwner = employee(11, EmployeeRole.OWNER, true); // any OWNER record, not only your own
        account(otherOwner, true);

        for (long id : new long[] {OWNER_ID, 11L}) {
            assertThatThrownBy(() -> service.changeStatus(actor, id, new EmployeeRequest.ChangeStatus(true)))
                    .isInstanceOf(SelfChangeNotAllowedException.class);
            assertThatThrownBy(() -> service.changeLoginStatus(actor, id, new EmployeeRequest.ChangeLoginStatus(true)))
                    .isInstanceOf(SelfChangeNotAllowedException.class);
            assertThatThrownBy(() -> service.resetPassword(actor, id, new EmployeeRequest.PasswordReset("New-temp-456")))
                    .isInstanceOf(SelfChangeNotAllowedException.class);
        }
        verify(encoder, never()).encode(any());
    }

    @Test
    void theCallersOwnRecordIsRefusedEvenIfItsRoleWereNotOwner() {
        AuthenticatedUser manager = new AuthenticatedUser(2L, 21L, BUSINESS, "Demo Coffee Co.", "M", "m@x.co", null,
                EmployeeRole.OWNER, null, NOW, false);
        Employee self = employee(21, EmployeeRole.MANAGER, true);
        account(self, true);

        assertThatThrownBy(() -> service.changeStatus(manager, 21L, new EmployeeRequest.ChangeStatus(false)))
                .isInstanceOf(SelfChangeNotAllowedException.class);
    }

    @Test
    void resetSetsAFreshTemporaryPasswordAndClearsTheLockButKeepsEnabledAndActive() {
        Employee e = employee(21, EmployeeRole.CASHIER, false);
        UserAccount a = account(e, false);
        a.setFailedLoginAttempts(4);
        a.setLockedUntil(NOW.plusSeconds(300));

        EmployeeResponse response = service.resetPassword(actor, 21L, new EmployeeRequest.PasswordReset("New-temp-456"));

        verify(encoder).encode("New-temp-456");
        verify(encoder, never()).matches(any(), any()); // may equal the current password: not compared
        assertThat(a.getPasswordHash()).isEqualTo("hashed");
        assertThat(a.getPasswordChangedAt()).isEqualTo(NOW);
        assertThat(a.isMustChangePassword()).isTrue();
        assertThat(a.getFailedLoginAttempts()).isZero();
        assertThat(a.getLockedUntil()).isNull();
        assertThat(a.isEnabled()).isFalse();
        assertThat(e.isActive()).isFalse();
        assertThat(response.login().passwordChangeRequired()).isTrue();
        assertThat(response.login().locked()).isFalse();
        assertThat(response.login().enabled()).isFalse();
    }

    @Test
    void unlockClearsTheLockAndCounterIsIdempotentAndAllowedOnTheOwner() {
        Employee owner = employee(OWNER_ID, EmployeeRole.OWNER, true);
        UserAccount a = account(owner, true);
        a.setFailedLoginAttempts(3);
        a.setLockedUntil(NOW.plusSeconds(300));

        assertThat(service.unlock(actor, OWNER_ID).login().locked()).isFalse();
        assertThat(a.getFailedLoginAttempts()).isZero();
        assertThat(a.getLockedUntil()).isNull();
        assertThat(a.getPasswordChangedAt()).isEqualTo(NOW.minusSeconds(5000)); // not a credential change
        assertThat(service.unlock(actor, OWNER_ID).login().locked()).isFalse();
    }

    @Test
    void unlockWorksForAnEmployeeWithoutBranches() {
        Employee e = employee(21, EmployeeRole.CASHIER, true);
        UserAccount a = account(e, true);
        a.setLockedUntil(NOW.plusSeconds(10));

        EmployeeResponse response = service.unlock(actor, 21L);

        assertThat(response.branches()).isEmpty();
        assertThat(response.login().locked()).isFalse();
    }
}
