package com.coffeehub.service.impl.branch;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.EmployeeRef;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.enumeration.BranchCurrency;
import com.coffeehub.exception.BranchCodeTakenException;
import com.coffeehub.exception.BranchNameTakenException;
import com.coffeehub.exception.LastActiveBranchException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.exception.ValidationFailedException.FieldIssue;
import com.coffeehub.model.Branch;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.BranchService;
import com.coffeehub.specification.BranchSpecification;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.branch.BranchStatusRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logs ids only. The business always comes from {@code actor} (the session), never from a request. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class BranchServiceImpl implements BranchService {

    private static final int TAX_RATE_SCALE = 2;
    private static final int COORDINATE_SCALE = 6;

    private final BranchRepository branchRepository;
    private final BusinessRepository businessRepository;
    private final EmployeeRepository employeeRepository;

    // --- reads ----------------------------------------------------------------------------------

    /** Two queries for the page and count, plus one for the names of createdBy / updatedBy: any page size. */
    @Override
    public PageResponse<BranchResponse> findAll(AuthenticatedUser actor, BranchRequestFilter filter) {
        Sort sort = Sort.by(filter.sortField().toOrder(filter.descending()), Sort.Order.asc("id")); // ties by id
        PageRequest pageable = PageRequest.of(filter.page(), filter.size(), sort);
        Page<Branch> page = branchRepository.findAll(BranchSpecification.of(actor.businessId(), filter), pageable);
        Map<Long, EmployeeRef> people = peopleBehind(actor.businessId(), page.getContent());
        return PageResponse.from(page, branch -> toResponse(branch, people));
    }

    @Override
    public BranchResponse findById(AuthenticatedUser actor, Long id) {
        return respond(actor, getOneOrThrow(actor, id));
    }

    // --- create / update ------------------------------------------------------------------------

    @Override
    @Transactional
    public BranchResponse create(AuthenticatedUser actor, BranchRequest request) {
        validateCoordinatePair(request);
        validateUnique(actor.businessId(), request, null);
        Branch branch = new Branch(businessRepository.getReferenceById(actor.businessId()), request.code(),
                request.name(), true); // new branches are active (contract 4.3)
        copyEditableFields(branch, request);
        branch.recordCreatedBy(actor.employeeId());
        Branch saved = save(branch);
        log.info("Branch {} created in business {} by employee {}", saved.getId(), actor.businessId(),
                actor.employeeId());
        return respond(actor, saved);
    }

    @Override
    @Transactional
    public BranchResponse update(AuthenticatedUser actor, Long id, BranchRequest request) {
        Branch branch = getOneOrThrow(actor, id);
        validateCoordinatePair(request);
        validateUnique(actor.businessId(), request, id);
        branch.setCode(request.code());
        branch.setName(request.name());
        copyEditableFields(branch, request);
        branch.setUpdatedBy(actor.employeeId());
        Branch saved = save(branch); // also fills updated_at before the response is built
        log.info("Branch {} updated by employee {}", id, actor.employeeId());
        return respond(actor, saved);
    }

    // --- status ---------------------------------------------------------------------------------

    @Override
    @Transactional
    public BranchResponse changeStatus(AuthenticatedUser actor, Long id, BranchStatusRequest request) {
        Branch branch = getOneOrThrow(actor, id);
        boolean isDeactivating = !request.active() && branch.isActive();
        if (isDeactivating) {
            refuseLastActiveBranch(actor.businessId());
        }
        if (request.active() != branch.isActive()) { // the same value again is allowed and changes nothing
            branch.setActive(request.active());
            branch.setUpdatedBy(actor.employeeId());
            branch = save(branch);
            log.info("Branch {} set active={} by employee {}", id, request.active(), actor.employeeId());
        }
        return respond(actor, branch);
    }

    // --- helpers --------------------------------------------------------------------------------

    private Branch getOneOrThrow(AuthenticatedUser actor, Long id) {
        return branchRepository.findByIdAndBusinessId(id, actor.businessId())
                .orElseThrow(ResourceNotFoundException::new);
    }

    /** contract 4.5 / C4. The business row is locked first so two parallel deactivations cannot both pass. */
    private void refuseLastActiveBranch(Long businessId) {
        businessRepository.findByIdForUpdate(businessId);
        if (branchRepository.countActiveByBusiness(businessId) <= 1) {
            throw new LastActiveBranchException();
        }
    }

    /** latitude and longitude are both given or both empty; the error goes on the missing one (contract 4.3). */
    private static void validateCoordinatePair(BranchRequest request) {
        List<FieldIssue> issues = new ArrayList<>();
        if (request.latitude() != null && request.longitude() == null) {
            issues.add(new FieldIssue("longitude", BranchConstant.LONGITUDE_MISSING));
        }
        if (request.longitude() != null && request.latitude() == null) {
            issues.add(new FieldIssue("latitude", BranchConstant.LATITUDE_MISSING));
        }
        if (!issues.isEmpty()) {
            throw new ValidationFailedException(issues);
        }
    }

    /** Code is checked before name. {@code excludeId} is the branch being edited, or null when creating. */
    private void validateUnique(Long businessId, BranchRequest request, Long excludeId) {
        boolean codeTaken = excludeId == null
                ? branchRepository.existsByCodeIgnoringCase(businessId, request.code())
                : branchRepository.existsByCodeIgnoringCaseAndIdNot(businessId, request.code(), excludeId);
        if (codeTaken) {
            throw new BranchCodeTakenException();
        }
        boolean nameTaken = excludeId == null
                ? branchRepository.existsByNameIgnoringCase(businessId, request.name())
                : branchRepository.existsByNameIgnoringCaseAndIdNot(businessId, request.name(), excludeId);
        if (nameTaken) {
            throw new BranchNameTakenException();
        }
    }

    /**
     * Copies the optional fields. PUT replaces everything, so an omitted field becomes null or its default.
     * Numbers get the scale of the database column, so the create response equals a later GET.
     */
    private static void copyEditableFields(Branch branch, BranchRequest request) {
        branch.setPhone(request.phone());
        branch.setAddress(request.address());
        branch.setCity(request.city());
        branch.setTimezone(request.timezone() == null ? BranchConstant.DEFAULT_TIMEZONE : request.timezone());
        branch.setCurrency(request.currency() == null
                ? BranchConstant.DEFAULT_CURRENCY : BranchCurrency.valueOf(request.currency()));
        branch.setTaxRate(request.taxRate() == null
                ? BigDecimal.ZERO.setScale(TAX_RATE_SCALE) : withScale(request.taxRate(), TAX_RATE_SCALE));
        branch.setLatitude(withScale(request.latitude(), COORDINATE_SCALE));
        branch.setLongitude(withScale(request.longitude(), COORDINATE_SCALE));
        branch.setReceiptFooter(request.receiptFooter());
    }

    private static BigDecimal withScale(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }

    private Branch save(Branch branch) {
        try {
            return branchRepository.saveAndFlush(branch);
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex); // two concurrent requests with the same code or name
        }
    }

    private BranchResponse respond(AuthenticatedUser actor, Branch branch) {
        return toResponse(branch, peopleBehind(actor.businessId(), List.of(branch)));
    }

    /** One query for the creators and editors of any number of branches, by employee id. */
    private Map<Long, EmployeeRef> peopleBehind(Long businessId, List<Branch> branches) {
        Set<Long> employeeIds = new HashSet<>();
        for (Branch branch : branches) {
            if (branch.getCreatedBy() != null) {
                employeeIds.add(branch.getCreatedBy());
            }
            if (branch.getUpdatedBy() != null) {
                employeeIds.add(branch.getUpdatedBy());
            }
        }
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        return employeeRepository.findRefsByBusinessAndIdIn(businessId, employeeIds).stream()
                .collect(Collectors.toMap(EmployeeRef::id, Function.identity()));
    }

    private static BranchResponse toResponse(Branch branch, Map<Long, EmployeeRef> people) {
        return BranchResponse.from(branch, refOf(people, branch.getCreatedBy()), refOf(people, branch.getUpdatedBy()));
    }

    /** Null when the branch has nobody recorded (Map.of() would throw on a null key, so check first). */
    private static EmployeeRef refOf(Map<Long, EmployeeRef> people, Long employeeId) {
        return employeeId == null ? null : people.get(employeeId);
    }

    /** A unique violation on lower(code) / lower(name) (the race the pre-check cannot see) becomes the same 409. */
    private static RuntimeException translate(DataIntegrityViolationException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                RuntimeException conflict = conflictFor(violation.getConstraintName());
                if (conflict != null) {
                    return conflict;
                }
            }
            RuntimeException conflict = conflictFor(cause.getMessage());
            if (conflict != null) {
                return conflict;
            }
        }
        return ex;
    }

    /** Matches an index name inside a constraint name or a driver message; null when it is neither index. */
    private static RuntimeException conflictFor(String text) {
        if (text == null) {
            return null;
        }
        if (text.contains(BranchConstant.CODE_UNIQUE_INDEX)) {
            return new BranchCodeTakenException();
        }
        if (text.contains(BranchConstant.NAME_UNIQUE_INDEX)) {
            return new BranchNameTakenException();
        }
        return null;
    }
}
