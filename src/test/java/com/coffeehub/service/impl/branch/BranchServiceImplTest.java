package com.coffeehub.service.impl.branch;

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

import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.EmployeeRef;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.enumeration.BranchCurrency;
import com.coffeehub.enumeration.BranchStatus;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.exception.BranchCodeTakenException;
import com.coffeehub.exception.BranchNameTakenException;
import com.coffeehub.exception.LastActiveBranchException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Branch;
import com.coffeehub.model.Business;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.branch.BranchStatusRequest;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BranchServiceImplTest {

    private static final long BUSINESS_ID = 3L;
    private static final long OWNER_ID = 10L;
    private static final long BRANCH_ID = 7L;
    private static final Instant CREATED = Instant.parse("2026-12-14T03:15:00Z");

    @Mock
    private BranchRepository branchRepository;
    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private EmployeeRepository employeeRepository;

    private BranchServiceImpl service;
    private AuthenticatedUser owner;

    @BeforeEach
    void setUp() {
        service = new BranchServiceImpl(branchRepository, businessRepository, employeeRepository);
        owner = new AuthenticatedUser(1L, OWNER_ID, BUSINESS_ID, "Demo Coffee Co.", "Demo Owner",
                "owner@example.test", null, EmployeeRole.OWNER, null, CREATED.plusSeconds(3600), false);
        when(businessRepository.getReferenceById(BUSINESS_ID)).thenReturn(new Business("Demo Coffee Co."));
        when(branchRepository.saveAndFlush(any(Branch.class))).thenAnswer(call -> {
            Branch branch = call.getArgument(0);
            if (branch.getId() == null) {
                ReflectionTestUtils.setField(branch, "id", BRANCH_ID);
            }
            ReflectionTestUtils.setField(branch, "createdAt", CREATED);
            ReflectionTestUtils.setField(branch, "updatedAt", CREATED);
            return branch;
        });
        when(employeeRepository.findRefsByBusinessAndIdIn(eq(BUSINESS_ID), anyCollection()))
                .thenReturn(List.of(new EmployeeRef(OWNER_ID, "Demo Owner")));
    }

    private static BranchRequest minimalRequest() {
        return new BranchRequest("TK-01", "Toul Kork", null, null, null, null, null, null, null, null, null);
    }

    private static BranchRequest fullRequest() {
        return new BranchRequest("TK-01", "Toul Kork", "+855 12 345 678", "St. 289", "Phnom Penh", "Asia/Bangkok",
                "KHR", new BigDecimal("10.5"), new BigDecimal("11.5812"), new BigDecimal("104.892345"), "Thank you!");
    }

    private Branch existingBranch(boolean active) {
        Branch branch = new Branch(new Business("Demo Coffee Co."), "OLD-1", "Old name", active);
        ReflectionTestUtils.setField(branch, "id", BRANCH_ID);
        ReflectionTestUtils.setField(branch, "createdAt", CREATED);
        ReflectionTestUtils.setField(branch, "updatedAt", CREATED);
        branch.setPhone("123");
        branch.setCity("Siem Reap");
        branch.setCurrency(BranchCurrency.KHR);
        branch.setTaxRate(new BigDecimal("7.00"));
        branch.recordCreatedBy(99L);
        return branch;
    }

    private void givenExistingBranch(Branch branch) {
        when(branchRepository.findByIdAndBusinessId(BRANCH_ID, BUSINESS_ID)).thenReturn(Optional.of(branch));
    }

    // --- create ---------------------------------------------------------------------------------

    @Test
    void create_minimalRequest_appliesDatabaseDefaultsAndIsActive() {
        BranchResponse response = service.create(owner, minimalRequest());

        assertThat(response.id()).isEqualTo(BRANCH_ID);
        assertThat(response.code()).isEqualTo("TK-01");
        assertThat(response.active()).isTrue();
        assertThat(response.timezone()).isEqualTo("Asia/Phnom_Penh");
        assertThat(response.currency()).isEqualTo(BranchCurrency.USD);
        assertThat(response.taxRate()).isEqualByComparingTo("0").hasScaleOf(2);
        assertThat(response.phone()).isNull();
        assertThat(response.latitude()).isNull();
        assertThat(response.longitude()).isNull();
    }

    @Test
    void create_setsCreatedByAndUpdatedByFromTheSignedInEmployee() {
        BranchResponse response = service.create(owner, minimalRequest());

        ArgumentCaptor<Branch> saved = ArgumentCaptor.forClass(Branch.class);
        verify(branchRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getCreatedBy()).isEqualTo(OWNER_ID);
        assertThat(saved.getValue().getUpdatedBy()).isEqualTo(OWNER_ID);
        assertThat(response.createdBy()).isEqualTo(new EmployeeRef(OWNER_ID, "Demo Owner"));
        assertThat(response.updatedBy()).isEqualTo(new EmployeeRef(OWNER_ID, "Demo Owner"));
    }

    @Test
    void create_usesTheBusinessOfTheSession() {
        service.create(owner, minimalRequest());

        verify(businessRepository).getReferenceById(BUSINESS_ID);
        verify(branchRepository).existsByCodeIgnoringCase(BUSINESS_ID, "TK-01");
        verify(branchRepository).existsByNameIgnoringCase(BUSINESS_ID, "Toul Kork");
    }

    @Test
    void create_fullRequest_copiesEveryFieldWithTheScaleOfTheColumn() {
        BranchResponse response = service.create(owner, fullRequest());

        assertThat(response.phone()).isEqualTo("+855 12 345 678");
        assertThat(response.address()).isEqualTo("St. 289");
        assertThat(response.city()).isEqualTo("Phnom Penh");
        assertThat(response.timezone()).isEqualTo("Asia/Bangkok");
        assertThat(response.currency()).isEqualTo(BranchCurrency.KHR);
        assertThat(response.taxRate()).isEqualTo(new BigDecimal("10.50"));
        assertThat(response.latitude()).isEqualTo(new BigDecimal("11.581200"));
        assertThat(response.longitude()).isEqualTo(new BigDecimal("104.892345"));
        assertThat(response.receiptFooter()).isEqualTo("Thank you!");
    }

    @Test
    void create_codeAlreadyUsed_throwsCodeTakenAndSavesNothing() {
        when(branchRepository.existsByCodeIgnoringCase(BUSINESS_ID, "TK-01")).thenReturn(true);

        assertThatThrownBy(() -> service.create(owner, minimalRequest())).isInstanceOf(BranchCodeTakenException.class);
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_nameAlreadyUsed_throwsNameTakenAndSavesNothing() {
        when(branchRepository.existsByNameIgnoringCase(BUSINESS_ID, "Toul Kork")).thenReturn(true);

        assertThatThrownBy(() -> service.create(owner, minimalRequest())).isInstanceOf(BranchNameTakenException.class);
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_codeAndNameBothUsed_reportsTheCodeFirst() {
        when(branchRepository.existsByCodeIgnoringCase(anyLong(), any())).thenReturn(true);
        when(branchRepository.existsByNameIgnoringCase(anyLong(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.create(owner, minimalRequest())).isInstanceOf(BranchCodeTakenException.class);
    }

    @Test
    void create_latitudeWithoutLongitude_failsOnLongitude() {
        BranchRequest request = new BranchRequest("TK-01", "Toul Kork", null, null, null, null, null, null,
                new BigDecimal("11.5"), null, null);

        assertThatThrownBy(() -> service.create(owner, request))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex ->
                        assertThat(ex.getIssues()).extracting("field").containsExactly("longitude"));
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_longitudeWithoutLatitude_failsOnLatitude() {
        BranchRequest request = new BranchRequest("TK-01", "Toul Kork", null, null, null, null, null, null,
                null, new BigDecimal("104.8"), null);

        assertThatThrownBy(() -> service.create(owner, request))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex ->
                        assertThat(ex.getIssues()).extracting("field").containsExactly("latitude"));
    }

    @Test
    void create_raceOnCodeIndex_isMappedToCodeTaken() {
        when(branchRepository.saveAndFlush(any())).thenThrow(uniqueViolation("uk_branches_business_code_lower"));

        assertThatThrownBy(() -> service.create(owner, minimalRequest())).isInstanceOf(BranchCodeTakenException.class);
    }

    @Test
    void create_raceOnNameIndex_isMappedToNameTaken() {
        when(branchRepository.saveAndFlush(any())).thenThrow(uniqueViolation("uk_branches_business_name_lower"));

        assertThatThrownBy(() -> service.create(owner, minimalRequest())).isInstanceOf(BranchNameTakenException.class);
    }

    @Test
    void create_raceReportedOnlyInTheDriverMessage_isStillMapped() {
        when(branchRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate key value"
                + " violates unique constraint \"uk_branches_business_name_lower\""));

        assertThatThrownBy(() -> service.create(owner, minimalRequest())).isInstanceOf(BranchNameTakenException.class);
    }

    @Test
    void create_otherIntegrityViolation_isNotHiddenAsAConflict() {
        DataIntegrityViolationException other = uniqueViolation("pk_branches");
        when(branchRepository.saveAndFlush(any())).thenThrow(other);

        assertThatThrownBy(() -> service.create(owner, minimalRequest())).isSameAs(other);
    }

    private static DataIntegrityViolationException uniqueViolation(String constraint) {
        return new DataIntegrityViolationException("could not execute statement",
                new ConstraintViolationException("duplicate", new SQLException("x"), constraint));
    }

    // --- read -----------------------------------------------------------------------------------

    @Test
    void findById_branchOfMyBusiness_returnsItWithCreatorName() {
        givenExistingBranch(existingBranch(true));
        when(employeeRepository.findRefsByBusinessAndIdIn(eq(BUSINESS_ID), anyCollection()))
                .thenReturn(List.of(new EmployeeRef(99L, "First Owner")));

        BranchResponse response = service.findById(owner, BRANCH_ID);

        assertThat(response.createdBy()).isEqualTo(new EmployeeRef(99L, "First Owner"));
        assertThat(response.updatedBy()).isEqualTo(new EmployeeRef(99L, "First Owner"));
    }

    @Test
    void findById_branchWithoutCreator_hasNullCreatedByAndUpdatedBy() {
        Branch seeded = new Branch(new Business("Demo Coffee Co."), "BR001", "Seeded", true);
        ReflectionTestUtils.setField(seeded, "id", BRANCH_ID);
        givenExistingBranch(seeded);

        BranchResponse response = service.findById(owner, BRANCH_ID);

        assertThat(response.createdBy()).isNull();
        assertThat(response.updatedBy()).isNull();
        verify(employeeRepository, never()).findRefsByBusinessAndIdIn(any(), any());
    }

    @Test
    void findById_branchOfAnotherBusinessOrMissing_throwsNotFound() {
        when(branchRepository.findByIdAndBusinessId(BRANCH_ID, BUSINESS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(owner, BRANCH_ID)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findAll_defaultsToNameAscendingThenIdAndLoadsNamesWithOneQuery() {
        Branch first = existingBranch(true);
        Branch second = existingBranch(false);
        ReflectionTestUtils.setField(second, "id", 8L);
        when(branchRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(first, second)));
        when(employeeRepository.findRefsByBusinessAndIdIn(eq(BUSINESS_ID), anyCollection()))
                .thenReturn(List.of(new EmployeeRef(99L, "First Owner")));

        PageResponse<BranchResponse> page =
                service.findAll(owner, new BranchRequestFilter(null, null, null, null, null));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(branchRepository).findAll(any(Specification.class), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        List<Sort.Order> orders = pageable.getValue().getSort().toList();
        assertThat(orders).extracting(Sort.Order::getProperty).containsExactly("name", "id");
        assertThat(orders.get(0).isAscending()).isTrue();
        assertThat(orders.get(0).isIgnoreCase()).isTrue();
        assertThat(page.content()).hasSize(2);
        assertThat(page.content().get(0).createdBy().fullName()).isEqualTo("First Owner");
        verify(employeeRepository, times(1)).findRefsByBusinessAndIdIn(eq(BUSINESS_ID), anyCollection());
    }

    @Test
    void findAll_sortByCreatedAtDescending_isNotCaseInsensitive() {
        Page<Branch> empty = new PageImpl<>(List.of());
        when(branchRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(empty);

        service.findAll(owner, new BranchRequestFilter(2, 50, "createdAt,desc", "tk", BranchStatus.ACTIVE));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(branchRepository).findAll(any(Specification.class), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(50);
        Sort.Order first = pageable.getValue().getSort().toList().get(0);
        assertThat(first.getProperty()).isEqualTo("createdAt");
        assertThat(first.isDescending()).isTrue();
        assertThat(first.isIgnoreCase()).isFalse();
        verify(employeeRepository, never()).findRefsByBusinessAndIdIn(any(), any());
    }

    // --- update ---------------------------------------------------------------------------------

    @Test
    void update_replacesEveryEditableFieldAndSetsUpdatedBy() {
        Branch branch = existingBranch(true);
        givenExistingBranch(branch);

        BranchResponse response = service.update(owner, BRANCH_ID, fullRequest());

        assertThat(response.code()).isEqualTo("TK-01");
        assertThat(response.name()).isEqualTo("Toul Kork");
        assertThat(response.city()).isEqualTo("Phnom Penh");
        assertThat(response.currency()).isEqualTo(BranchCurrency.KHR);
        assertThat(branch.getUpdatedBy()).isEqualTo(OWNER_ID);
        assertThat(branch.getCreatedBy()).isEqualTo(99L); // never changes
    }

    @Test
    void update_omittedOptionalFields_becomeNullOrDefault() {
        Branch branch = existingBranch(true);
        givenExistingBranch(branch);

        BranchResponse response = service.update(owner, BRANCH_ID, minimalRequest());

        assertThat(response.phone()).isNull();
        assertThat(response.city()).isNull();
        assertThat(response.currency()).isEqualTo(BranchCurrency.USD);
        assertThat(response.taxRate()).isEqualByComparingTo("0");
        assertThat(response.timezone()).isEqualTo("Asia/Phnom_Penh");
    }

    @Test
    void update_inactiveBranch_isAllowedAndStaysInactive() {
        Branch branch = existingBranch(false);
        givenExistingBranch(branch);

        BranchResponse response = service.update(owner, BRANCH_ID, minimalRequest());

        assertThat(response.active()).isFalse();
    }

    @Test
    void update_checksUniquenessIgnoringTheBranchItself() {
        givenExistingBranch(existingBranch(true));

        service.update(owner, BRANCH_ID, minimalRequest());

        verify(branchRepository).existsByCodeIgnoringCaseAndIdNot(BUSINESS_ID, "TK-01", BRANCH_ID);
        verify(branchRepository).existsByNameIgnoringCaseAndIdNot(BUSINESS_ID, "Toul Kork", BRANCH_ID);
    }

    @Test
    void update_codeUsedByAnotherBranch_throwsCodeTaken() {
        givenExistingBranch(existingBranch(true));
        when(branchRepository.existsByCodeIgnoringCaseAndIdNot(BUSINESS_ID, "TK-01", BRANCH_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.update(owner, BRANCH_ID, minimalRequest()))
                .isInstanceOf(BranchCodeTakenException.class);
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void update_nameUsedByAnotherBranch_throwsNameTaken() {
        givenExistingBranch(existingBranch(true));
        when(branchRepository.existsByNameIgnoringCaseAndIdNot(BUSINESS_ID, "Toul Kork", BRANCH_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.update(owner, BRANCH_ID, minimalRequest()))
                .isInstanceOf(BranchNameTakenException.class);
    }

    @Test
    void update_branchOfAnotherBusiness_throwsNotFoundAndChangesNothing() {
        when(branchRepository.findByIdAndBusinessId(BRANCH_ID, BUSINESS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(owner, BRANCH_ID, minimalRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void update_coordinatesNotAPair_failsValidation() {
        givenExistingBranch(existingBranch(true));
        BranchRequest request = new BranchRequest("TK-01", "Toul Kork", null, null, null, null, null, null,
                null, new BigDecimal("104.8"), null);

        assertThatThrownBy(() -> service.update(owner, BRANCH_ID, request)).isInstanceOf(ValidationFailedException.class);
    }

    @Test
    void update_raceOnUniqueIndex_isMappedToConflict() {
        givenExistingBranch(existingBranch(true));
        when(branchRepository.saveAndFlush(any())).thenThrow(uniqueViolation("uk_branches_business_code_lower"));

        assertThatThrownBy(() -> service.update(owner, BRANCH_ID, minimalRequest()))
                .isInstanceOf(BranchCodeTakenException.class);
    }

    // --- status ---------------------------------------------------------------------------------

    @Test
    void changeStatus_deactivateWhenAnotherBranchIsActive_works() {
        Branch branch = existingBranch(true);
        givenExistingBranch(branch);
        when(branchRepository.countActiveByBusiness(BUSINESS_ID)).thenReturn(2L);

        BranchResponse response = service.changeStatus(owner, BRANCH_ID, new BranchStatusRequest(false));

        assertThat(response.active()).isFalse();
        assertThat(branch.getUpdatedBy()).isEqualTo(OWNER_ID);
        verify(businessRepository).findByIdForUpdate(BUSINESS_ID);
    }

    @Test
    void changeStatus_deactivateTheLastActiveBranch_throwsAndChangesNothing() {
        Branch branch = existingBranch(true);
        givenExistingBranch(branch);
        when(branchRepository.countActiveByBusiness(BUSINESS_ID)).thenReturn(1L);

        assertThatThrownBy(() -> service.changeStatus(owner, BRANCH_ID, new BranchStatusRequest(false)))
                .isInstanceOf(LastActiveBranchException.class);
        assertThat(branch.isActive()).isTrue();
        verify(branchRepository, never()).saveAndFlush(any());
    }

    @Test
    void changeStatus_reactivate_doesNotCheckTheLastActiveRule() {
        Branch branch = existingBranch(false);
        givenExistingBranch(branch);

        BranchResponse response = service.changeStatus(owner, BRANCH_ID, new BranchStatusRequest(true));

        assertThat(response.active()).isTrue();
        verify(branchRepository, never()).countActiveByBusiness(anyLong());
    }

    @Test
    void changeStatus_sameValueAgain_isAllowedAndChangesNothing() {
        Branch inactive = existingBranch(false);
        givenExistingBranch(inactive);

        BranchResponse response = service.changeStatus(owner, BRANCH_ID, new BranchStatusRequest(false));

        assertThat(response.active()).isFalse();
        verify(branchRepository, never()).saveAndFlush(any());
        verify(branchRepository, never()).countActiveByBusiness(anyLong());
    }

    @Test
    void changeStatus_branchOfAnotherBusiness_throwsNotFound() {
        when(branchRepository.findByIdAndBusinessId(BRANCH_ID, BUSINESS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(owner, BRANCH_ID, new BranchStatusRequest(true)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
