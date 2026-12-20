package com.coffeehub.service.impl.branch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Branch;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.EmployeeBranchRepository;
import com.coffeehub.repository.EmployeeBranchRepository.BranchEmployeeCount;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.common.StatusRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BranchServiceImplTest {

    @Mock
    private BranchRepository branchRepository;
    @Mock
    private EmployeeBranchRepository employeeBranchRepository;

    @InjectMocks
    private BranchServiceImpl service;

    /** Built with setters, the way Jackson fills it from JSON (so the text is trimmed the same way). */
    private static BranchRequest request(String code, String name) {
        BranchRequest request = new BranchRequest();
        request.setCode(code);
        request.setName(name);
        request.setNameEn(" BKK1 ");
        request.setPhone("   ");
        request.setAddress("St. 278");
        request.setCity("Phnom Penh");
        return request;
    }

    private static Branch branch(long id, String code, String name, boolean active) {
        Branch branch = new Branch(code, name);
        ReflectionTestUtils.setField(branch, "id", id);
        branch.setActive(active);
        return branch;
    }

    /** A row as the repository returns it (Spring Data builds these from the query; in a test we write one). */
    private static BranchEmployeeCount employeeCount(long branchId, long count) {
        return new BranchEmployeeCount() {
            @Override
            public Long getBranchId() {
                return branchId;
            }

            @Override
            public Long getEmployeeCount() {
                return count;
            }
        };
    }

    private static StatusRequest status(boolean active) {
        StatusRequest request = new StatusRequest();
        request.setActive(active);
        return request;
    }

    // --- list -----------------------------------------------------------------------------------

    @Test
    @SuppressWarnings("unchecked")
    void findAll_addsIdAsTieBreakAndTheEmployeeCounts() {
        Branch first = branch(1L, "DT-01", "ផ្សារថ្មី", true);
        Branch second = branch(2L, "RS-01", "ទួលគោក", true);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(branchRepository.findAll(any(Specification.class), pageable.capture()))
                .thenAnswer(call -> new PageImpl<>(List.of(first, second), call.getArgument(1), 2));
        when(employeeBranchRepository.countActiveEmployees(List.of(1L, 2L)))
                .thenReturn(List.of(employeeCount(1L, 4)));

        PageResponse<BranchResponse> page = service.findAll(new BranchRequestFilter(null, null),
                PageRequest.of(0, 20, Sort.by("code")));

        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("code").and(Sort.by("id")));
        assertThat(page.getContent()).extracting(BranchResponse::getEmployeeCount).containsExactly(4L, 0L);
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    @SuppressWarnings("unchecked")
    void findAll_keepsTheRequestedPageSizeAndSortDirection() {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(branchRepository.findAll(any(Specification.class), pageable.capture()))
                .thenAnswer(call -> Page.empty(call.getArgument(1)));

        PageResponse<BranchResponse> page = service.findAll(new BranchRequestFilter("x", true),
                PageRequest.of(2, 5, Sort.by(Sort.Direction.DESC, "name")));

        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
        assertThat(pageable.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Direction.DESC, "name").and(Sort.by("id")));
        assertThat(page.getContent()).isEmpty();
        verify(employeeBranchRepository, never()).countActiveEmployees(anyCollection());
    }

    @Test
    @SuppressWarnings("unchecked")
    void findAll_unknownSortField_throwsValidationFailedOnSort() {
        PageRequest byPhone = PageRequest.of(0, 20, Sort.by("phone"));

        assertThatThrownBy(() -> service.findAll(new BranchRequestFilter(null, null), byPhone))
                .isInstanceOf(ValidationFailedException.class);
        verify(branchRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    // --- one ------------------------------------------------------------------------------------

    @Test
    void findById_unknownId_throwsNotFound() {
        when(branchRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // --- create ---------------------------------------------------------------------------------

    @Test
    void create_storesCodeUpperCaseAndTrimsText() {
        when(branchRepository.findByCodeIgnoringCase("bkk-01")).thenReturn(Optional.empty());
        when(branchRepository.findByNameIgnoringCase("បឹងកេងកង")).thenReturn(Optional.empty());
        when(branchRepository.saveAndFlush(any(Branch.class))).thenAnswer(call -> call.getArgument(0));

        BranchResponse created = service.create(request(" bkk-01 ", " បឹងកេងកង "));

        assertThat(created.getCode()).isEqualTo("BKK-01");
        assertThat(created.getName()).isEqualTo("បឹងកេងកង");
        assertThat(created.getNameEn()).isEqualTo("BKK1");
        assertThat(created.getPhone()).isNull();
        assertThat(created.getCity()).isEqualTo("Phnom Penh");
        assertThat(created.isActive()).isTrue();
        assertThat(created.getEmployeeCount()).isZero();
    }

    @Test
    void create_codeTaken_throwsBranchCodeTakenBeforeCheckingTheName() {
        when(branchRepository.findByCodeIgnoringCase("DT-01"))
                .thenReturn(Optional.of(branch(1L, "DT-01", "ផ្សារថ្មី", true)));

        assertThatThrownBy(() -> service.create(request("DT-01", "ផ្សារថ្មី")))
                .isInstanceOf(ConflictException.class)
                .extracting("code").isEqualTo(ErrorCode.BRANCH_CODE_TAKEN);
        verify(branchRepository, never()).findByNameIgnoringCase(any());
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_nameTaken_throwsBranchNameTaken() {
        when(branchRepository.findByCodeIgnoringCase("NEW-01")).thenReturn(Optional.empty());
        when(branchRepository.findByNameIgnoringCase("ផ្សារថ្មី"))
                .thenReturn(Optional.of(branch(1L, "DT-01", "ផ្សារថ្មី", true)));

        assertThatThrownBy(() -> service.create(request("NEW-01", "ផ្សារថ្មី")))
                .isInstanceOf(ConflictException.class)
                .extracting("code").isEqualTo(ErrorCode.BRANCH_NAME_TAKEN);
    }

    // --- update ---------------------------------------------------------------------------------

    @Test
    void update_branchMayKeepItsOwnCodeAndName() {
        Branch existing = branch(1L, "DT-01", "ផ្សារថ្មី", true);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(branchRepository.findByCodeIgnoringCase("dt-01")).thenReturn(Optional.of(existing));
        when(branchRepository.findByNameIgnoringCase("ផ្សារថ្មី")).thenReturn(Optional.of(existing));
        when(branchRepository.saveAndFlush(existing)).thenReturn(existing);
        when(employeeBranchRepository.countActiveEmployees(List.of(1L)))
                .thenReturn(List.of(employeeCount(1L, 3)));

        BranchResponse updated = service.update(1L, request("dt-01", "ផ្សារថ្មី"));

        assertThat(updated.getCode()).isEqualTo("DT-01");
        assertThat(updated.getAddress()).isEqualTo("St. 278");
        assertThat(updated.getEmployeeCount()).isEqualTo(3);
    }

    @Test
    void update_codeOfAnotherBranch_throwsBranchCodeTaken() {
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch(1L, "DT-01", "ផ្សារថ្មី", true)));
        when(branchRepository.findByCodeIgnoringCase("RS-01"))
                .thenReturn(Optional.of(branch(2L, "RS-01", "ទួលគោក", true)));

        assertThatThrownBy(() -> service.update(1L, request("RS-01", "ផ្សារថ្មី")))
                .isInstanceOf(ConflictException.class)
                .extracting("code").isEqualTo(ErrorCode.BRANCH_CODE_TAKEN);
    }

    @Test
    void update_unknownId_throwsNotFound() {
        when(branchRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(9L, request("X-01", "x")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- status ---------------------------------------------------------------------------------

    @Test
    void changeStatus_lastActiveBranch_throwsLastActiveBranch() {
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch(1L, "DT-01", "ផ្សារថ្មី", true)));
        when(branchRepository.countByActiveTrue()).thenReturn(1L);

        assertThatThrownBy(() -> service.changeStatus(1L, status(false)))
                .isInstanceOf(ConflictException.class)
                .extracting("code").isEqualTo(ErrorCode.LAST_ACTIVE_BRANCH);
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void changeStatus_deactivatesWhenAnotherBranchIsStillActive() {
        Branch existing = branch(1L, "DT-01", "ផ្សារថ្មី", true);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(branchRepository.countByActiveTrue()).thenReturn(2L);
        when(branchRepository.saveAndFlush(existing)).thenReturn(existing);

        BranchResponse changed = service.changeStatus(1L, status(false));

        assertThat(changed.isActive()).isFalse();
    }

    @Test
    void changeStatus_reactivatingNeverCountsActiveBranches() {
        Branch existing = branch(1L, "DT-01", "ផ្សារថ្មី", false);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(branchRepository.saveAndFlush(existing)).thenReturn(existing);

        BranchResponse changed = service.changeStatus(1L, status(true));

        assertThat(changed.isActive()).isTrue();
        verify(branchRepository, never()).countByActiveTrue();
    }
}
