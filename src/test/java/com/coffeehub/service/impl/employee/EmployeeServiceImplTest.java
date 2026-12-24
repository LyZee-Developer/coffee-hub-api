package com.coffeehub.service.impl.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.exception.ApiException;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Branch;
import com.coffeehub.model.Employee;
import com.coffeehub.model.EmployeeBranch;
import com.coffeehub.model.Role;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.EmployeeBranchRepository;
import com.coffeehub.repository.EmployeeBranchRepository.EmployeeBranchRow;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.RoleRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.repository.UserAccountRepository.EmployeeUsername;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.employee.EmployeeRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private EmployeeBranchRepository employeeBranchRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private BranchRepository branchRepository;
    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private EmployeeServiceImpl service;

    private static final Role OWNER = role(1L, RoleConstant.OWNER, true);
    private static final Role CASHIER = role(3L, RoleConstant.CASHIER, true);
    private static final Role OLD_ROLE = role(9L, "OLD", false);
    private static final Branch RIVERSIDE = branch(2L, "RS-01", true);
    private static final Branch CLOSED = branch(5L, "CL-01", false);

    // --- helpers --------------------------------------------------------------------------------

    private static Role role(long id, String code, boolean active) {
        Role role = new Role(code, "តួនាទី");
        ReflectionTestUtils.setField(role, "id", id);
        role.setActive(active);
        return role;
    }

    private static Branch branch(long id, String code, boolean active) {
        Branch branch = new Branch(code, "សាខា " + code);
        ReflectionTestUtils.setField(branch, "id", id);
        branch.setActive(active);
        return branch;
    }

    private static Employee employee(long id, Role role, boolean active) {
        Employee employee = new Employee(role, "ស្រីនាង", Gender.FEMALE);
        ReflectionTestUtils.setField(employee, "id", id);
        ReflectionTestUtils.setField(employee, "employeeCode", "EMP" + id);
        employee.setActive(active);
        return employee;
    }

    /** Built with setters, the way Jackson fills it from JSON. */
    private static EmployeeRequest request(Long roleId, List<Long> branchIds) {
        EmployeeRequest request = new EmployeeRequest();
        request.setFullName("ស្រីនាង");
        request.setFullNameEn("Sreyneang");
        request.setGender(Gender.FEMALE);
        request.setPhone1("012 111 222");
        request.setCardIdentityNo("010203040");
        request.setHireDate(LocalDate.of(2026, 1, 5));
        request.setRoleId(roleId);
        request.setBranchIds(branchIds);
        return request;
    }

    private static StatusRequest status(boolean active) {
        StatusRequest request = new StatusRequest();
        request.setActive(active);
        return request;
    }

    /** A row as the repository returns it (Spring Data builds these from the query; in a test we write one). */
    private static EmployeeBranchRow branchRow(long employeeId, Branch branch) {
        return new EmployeeBranchRow() {
            public Long getEmployeeId() { return employeeId; }
            public Long getBranchId() { return branch.getId(); }
            public String getCode() { return branch.getCode(); }
            public String getName() { return branch.getName(); }
            public String getNameEn() { return null; }
        };
    }

    private static EmployeeUsername username(long employeeId, String username) {
        return new EmployeeUsername() {
            public Long getEmployeeId() { return employeeId; }
            public String getUsername() { return username; }
        };
    }

    /** saveAndFlush returns what it gets; for a new employee it gives it id 1091 and code EMP1091, as the insert does. */
    private void savesReturnTheEntity() {
        when(employeeRepository.saveAndFlush(any())).thenAnswer(call -> {
            Employee saved = call.getArgument(0);
            if (saved.getId() == null) {
                ReflectionTestUtils.setField(saved, "id", 1091L);
                ReflectionTestUtils.setField(saved, "employeeCode", "EMP1091");
            }
            return saved;
        });
    }

    private static String fieldOf(ApiException ex) {
        return ex.getFieldErrors().get(0).getField();
    }

    // --- list -----------------------------------------------------------------------------------

    @Test
    @SuppressWarnings("unchecked")
    void findAll_addsIdTieBreakAndFillsBranchesAndLoginInOneQueryEach() {
        Employee sreyneang = employee(1091L, CASHIER, true);
        Employee owner = employee(1090L, OWNER, true);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(employeeRepository.findAll(any(Specification.class), pageable.capture()))
                .thenReturn(new PageImpl<>(List.of(owner, sreyneang), PageRequest.of(0, 20), 2));
        when(employeeBranchRepository.findActiveBranchesOf(List.of(1090L, 1091L)))
                .thenReturn(List.of(branchRow(1091L, RIVERSIDE), branchRow(1090L, RIVERSIDE)));
        when(userAccountRepository.findUsernamesOf(List.of(1090L, 1091L)))
                .thenReturn(List.of(username(1091L, "sreyneang")));

        PageResponse<EmployeeResponse> page = service.findAll(
                new EmployeeRequestFilter(), PageRequest.of(0, 20, Sort.by("employeeCode")));

        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("employeeCode").and(Sort.by("id")));
        EmployeeResponse ownerRow = page.getContent().get(0);
        EmployeeResponse cashierRow = page.getContent().get(1);
        assertThat(ownerRow.getBranches()).isEmpty(); // an owner works in every branch
        assertThat(ownerRow.isHasLogin()).isFalse();
        assertThat(cashierRow.getBranches()).extracting("code").containsExactly("RS-01");
        assertThat(cashierRow.isHasLogin()).isTrue();
        assertThat(cashierRow.getUsername()).isEqualTo("sreyneang");
    }

    @Test
    void findAll_unknownSortField_throwsValidationFailedOnSort() {
        assertThatThrownBy(() -> service.findAll(new EmployeeRequestFilter(),
                PageRequest.of(0, 20, Sort.by("phone1"))))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(fieldOf(ex)).isEqualTo("sort"));
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        when(employeeRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(7L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // --- create ---------------------------------------------------------------------------------

    @Test
    void create_savesTheFieldsAndLinksTheBranches() {
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeRepository.findByCardIdentityNoIgnoringCase("010203040")).thenReturn(Optional.empty());
        when(employeeBranchRepository.findByEmployeeId(1091L)).thenReturn(List.of());
        when(employeeBranchRepository.findActiveBranchesOf(List.of(1091L))).thenReturn(List.of(branchRow(1091L, RIVERSIDE)));
        savesReturnTheEntity();

        EmployeeResponse created = service.create(request(3L, List.of(2L)));

        assertThat(created.getEmployeeCode()).isEqualTo("EMP1091");
        assertThat(created.getFullName()).isEqualTo("ស្រីនាង");
        assertThat(created.getPhone1()).isEqualTo("012 111 222");
        assertThat(created.isActive()).isTrue();
        assertThat(created.getRole().getCode()).isEqualTo("CASHIER");
        assertThat(created.getBranches()).extracting("id").containsExactly(2L);
        ArgumentCaptor<List<EmployeeBranch>> links = ArgumentCaptor.forClass(List.class);
        verify(employeeBranchRepository).saveAllAndFlush(links.capture());
        assertThat(links.getValue()).singleElement().satisfies(link -> {
            assertThat(link.getBranch()).isSameAs(RIVERSIDE);
            assertThat(link.isActive()).isTrue();
        });
    }

    @Test
    void create_ownerIgnoresBranchIds() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(OWNER));
        when(employeeBranchRepository.findByEmployeeId(1091L)).thenReturn(List.of());
        savesReturnTheEntity();

        EmployeeResponse created = service.create(request(1L, null));

        assertThat(created.getBranches()).isEmpty();
        verify(branchRepository, never()).findAllById(any());
    }

    @Test
    void create_withoutRole_isSavedButStillNeedsABranch() {
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeBranchRepository.findByEmployeeId(1091L)).thenReturn(List.of());
        savesReturnTheEntity();

        assertThat(service.create(request(null, List.of(2L))).getRole()).isNull();
        assertThatThrownBy(() -> service.create(request(null, null)))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(fieldOf(ex)).isEqualTo("branchIds"));
    }

    @Test
    void create_inactiveOrUnknownRole_isRefusedOnRoleId() {
        when(roleRepository.findById(9L)).thenReturn(Optional.of(OLD_ROLE));
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        for (long roleId : new long[] {9L, 99L}) {
            assertThatThrownBy(() -> service.create(request(roleId, List.of(2L))))
                    .isInstanceOfSatisfying(ValidationFailedException.class,
                            ex -> assertThat(fieldOf(ex)).isEqualTo("roleId"));
        }
        verify(employeeRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_branchRules_areCheckedOnBranchIds() {
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(5L))).thenReturn(List.of(CLOSED));
        when(branchRepository.findAllById(List.of(77L))).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(request(3L, List.of())))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getFieldErrors().get(0).getMessage()).isEqualTo(EmployeeConstant.BRANCHES_REQUIRED));
        assertThatThrownBy(() -> service.create(request(3L, List.of(2L, 2L))))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getFieldErrors().get(0).getMessage()).isEqualTo(EmployeeConstant.BRANCHES_DUPLICATE));
        for (List<Long> ids : List.of(List.of(5L), List.of(77L))) {
            assertThatThrownBy(() -> service.create(request(3L, ids)))
                    .isInstanceOfSatisfying(ValidationFailedException.class,
                            ex -> assertThat(ex.getFieldErrors().get(0).getMessage()).isEqualTo(EmployeeConstant.BRANCHES_INVALID));
        }
    }

    @Test
    void create_endDateBeforeHireDate_isRefusedOnEndDate() {
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        EmployeeRequest request = request(3L, List.of(2L));
        request.setEndDate(LocalDate.of(2026, 1, 4));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(fieldOf(ex)).isEqualTo("endDate"));
    }

    @Test
    void create_cardNumberOfAnotherEmployee_is409() {
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeRepository.findByCardIdentityNoIgnoringCase("010203040"))
                .thenReturn(Optional.of(employee(1095L, CASHIER, true)));

        assertThatThrownBy(() -> service.create(request(3L, List.of(2L))))
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.CARD_IDENTITY_TAKEN);
                    assertThat(fieldOf(ex)).isEqualTo("cardIdentityNo");
                });
    }

    // --- update ---------------------------------------------------------------------------------

    @Test
    void update_keepsItsOwnCardNumberAndReplacesTheBranchSetWithoutDeleting() {
        Employee sreyneang = employee(1091L, CASHIER, true);
        Branch downtown = branch(1L, "DT-01", true);
        EmployeeBranch oldDowntown = new EmployeeBranch(sreyneang, downtown);
        EmployeeBranch oldRiverside = new EmployeeBranch(sreyneang, RIVERSIDE);
        oldRiverside.setActive(false);
        when(employeeRepository.findById(1091L)).thenReturn(Optional.of(sreyneang));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeRepository.findByCardIdentityNoIgnoringCase("010203040")).thenReturn(Optional.of(sreyneang));
        when(employeeBranchRepository.findByEmployeeId(1091L)).thenReturn(new ArrayList<>(List.of(oldDowntown, oldRiverside)));
        savesReturnTheEntity();

        service.update(1091L, request(3L, List.of(2L)));

        assertThat(oldDowntown.isActive()).isFalse(); // removed: switched off, not deleted
        assertThat(oldRiverside.isActive()).isTrue(); // chosen again: old row switched back on
        ArgumentCaptor<List<EmployeeBranch>> links = ArgumentCaptor.forClass(List.class);
        verify(employeeBranchRepository).saveAllAndFlush(links.capture());
        assertThat(links.getValue()).containsExactly(oldDowntown, oldRiverside); // no new row
        verify(employeeBranchRepository, never()).delete(any());
    }

    @Test
    void update_lastActiveOwnerToAnotherRole_is409OnRoleId() {
        Employee owner = employee(1090L, OWNER, true);
        when(employeeRepository.findById(1090L)).thenReturn(Optional.of(owner));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeRepository.findByCardIdentityNoIgnoringCase(any())).thenReturn(Optional.empty());
        when(employeeRepository.countActiveWithRole(RoleConstant.OWNER)).thenReturn(1L);

        assertThatThrownBy(() -> service.update(1090L, request(3L, List.of(2L))))
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.LAST_ACTIVE_OWNER);
                    assertThat(fieldOf(ex)).isEqualTo("roleId");
                });
        verify(employeeRepository, never()).saveAndFlush(any());
    }

    @Test
    void update_givesARoleLaterAndCanTakeItAway() {
        when(employeeRepository.findById(1091L)).thenReturn(Optional.of(employee(1091L, null, true)));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeBranchRepository.findByEmployeeId(1091L)).thenReturn(List.of());
        savesReturnTheEntity();

        assertThat(service.update(1091L, request(3L, List.of(2L))).getRole().getCode()).isEqualTo("CASHIER");
        assertThat(service.update(1091L, request(null, List.of(2L))).getRole()).isNull();
    }

    @Test
    void update_removingTheRoleOfTheLastActiveOwner_is409() {
        when(employeeRepository.findById(1090L)).thenReturn(Optional.of(employee(1090L, OWNER, true)));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeRepository.countActiveWithRole(RoleConstant.OWNER)).thenReturn(1L);

        assertThatThrownBy(() -> service.update(1090L, request(null, List.of(2L))))
                .isInstanceOfSatisfying(ConflictException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.LAST_ACTIVE_OWNER));
    }

    @Test
    void update_anOwnerMayBecomeCashierWhenAnotherOwnerIsActive() {
        Employee owner = employee(1090L, OWNER, true);
        when(employeeRepository.findById(1090L)).thenReturn(Optional.of(owner));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(CASHIER));
        when(branchRepository.findAllById(List.of(2L))).thenReturn(List.of(RIVERSIDE));
        when(employeeRepository.findByCardIdentityNoIgnoringCase(any())).thenReturn(Optional.empty());
        when(employeeRepository.countActiveWithRole(RoleConstant.OWNER)).thenReturn(2L);
        when(employeeBranchRepository.findByEmployeeId(1090L)).thenReturn(List.of());
        savesReturnTheEntity();

        EmployeeResponse updated = service.update(1090L, request(3L, List.of(2L)));

        assertThat(updated.getRole().getCode()).isEqualTo("CASHIER");
    }

    // --- status ---------------------------------------------------------------------------------

    @Test
    void changeStatus_deactivatingTheLastActiveOwner_is409OnActive() {
        when(employeeRepository.findById(1090L)).thenReturn(Optional.of(employee(1090L, OWNER, true)));
        when(employeeRepository.countActiveWithRole(RoleConstant.OWNER)).thenReturn(1L);

        assertThatThrownBy(() -> service.changeStatus(1090L, status(false)))
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.LAST_ACTIVE_OWNER);
                    assertThat(fieldOf(ex)).isEqualTo("active");
                });
    }

    @Test
    void changeStatus_deactivatesACashier() {
        when(employeeRepository.findById(1091L)).thenReturn(Optional.of(employee(1091L, CASHIER, true)));
        savesReturnTheEntity();

        EmployeeResponse changed = service.changeStatus(1091L, status(false));

        assertThat(changed.isActive()).isFalse();
        verify(employeeRepository, never()).countActiveWithRole(any());
    }

}
