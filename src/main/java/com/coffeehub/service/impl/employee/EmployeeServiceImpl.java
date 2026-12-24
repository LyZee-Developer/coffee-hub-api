package com.coffeehub.service.impl.employee;

import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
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
import com.coffeehub.service.EmployeeService;
import com.coffeehub.specification.EmployeeSpecification;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.employee.EmployeeRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeServiceImpl implements EmployeeService {

    private static final String ID = "id";

    private final EmployeeRepository employeeRepository;
    private final EmployeeBranchRepository employeeBranchRepository;
    private final RoleRepository roleRepository;
    private final BranchRepository branchRepository;
    private final UserAccountRepository userAccountRepository;

    @Override
    public PageResponse<EmployeeResponse> findAll(EmployeeRequestFilter filter, Pageable pageable) {
        checkSortFields(pageable.getSort());
        Page<Employee> employees = employeeRepository.findAll(EmployeeSpecification.of(filter), withIdTieBreak(pageable));
        List<Long> employeeIds = employees.getContent().stream().map(Employee::getId).toList();
        Map<Long, List<BranchSummary>> branches = loadBranches(employeeIds);
        Map<Long, String> usernames = loadUsernames(employeeIds);
        return PageResponse.from(employees, employee -> toResponse(employee, branches, usernames));
    }

    @Override
    public EmployeeResponse findById(Long id) {
        return toResponse(getOneOrThrow(id));
    }

    @Override
    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        Role role = getActiveRole(request.getRoleId());
        List<Branch> branches = getBranchesFor(role, request.getBranchIds());
        checkDates(request);
        checkCardIdentityIsFree(request.getCardIdentityNo(), null);

        Employee employee = new Employee(role, request.getFullName(), request.getGender());
        mapData(employee, request);
        Employee saved = employeeRepository.saveAndFlush(employee); // the insert fills employee_code (EMP + id)
        replaceBranches(saved, branches);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getOneOrThrow(id);
        Role role = getActiveRole(request.getRoleId());
        List<Branch> branches = getBranchesFor(role, request.getBranchIds());
        checkDates(request);
        checkCardIdentityIsFree(request.getCardIdentityNo(), id);
        if (isLastActiveOwner(employee) && !isOwner(role)) {
            throw new ConflictException(ErrorCode.LAST_ACTIVE_OWNER, "roleId", EmployeeConstant.LAST_ACTIVE_OWNER);
        }

        employee.setRole(role);
        employee.setFullName(request.getFullName());
        employee.setGender(request.getGender());
        mapData(employee, request);
        Employee saved = employeeRepository.saveAndFlush(employee);
        replaceBranches(saved, branches);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public EmployeeResponse changeStatus(Long id, StatusRequest request) {
        Employee employee = getOneOrThrow(id);
        boolean deactivating = employee.isActive() && !request.getActive();
        if (deactivating && isLastActiveOwner(employee)) {
            // contract 4.5
            throw new ConflictException(ErrorCode.LAST_ACTIVE_OWNER, "active", EmployeeConstant.LAST_ACTIVE_OWNER);
        }
        employee.setActive(request.getActive());
        Employee saved = employeeRepository.saveAndFlush(employee);
        return toResponse(saved);
    }

    // --- checks ---------------------------------------------------------------------------------

    private Employee getOneOrThrow(Long id) {
        return employeeRepository.findById(id).orElseThrow(ResourceNotFoundException::new);
    }

    /** Null means the employee has no role yet. */
    private Role getActiveRole(Long roleId) {
        if (roleId == null) {
            return null;
        }
        return roleRepository.findById(roleId)
                .filter(Role::isActive)
                .orElseThrow(() -> new ValidationFailedException("roleId", EmployeeConstant.ROLE_INVALID));
    }

    /**
     * The branches to link. An OWNER works in every branch, so they get none and {@code branchIds} is ignored.
     * Everyone else needs at least one, each an active branch, each only once.
     */
    private List<Branch> getBranchesFor(Role role, List<Long> branchIds) {
        if (isOwner(role)) {
            return List.of();
        }
        if (branchIds == null || branchIds.isEmpty()) {
            throw new ValidationFailedException("branchIds", EmployeeConstant.BRANCHES_REQUIRED);
        }
        if (new HashSet<>(branchIds).size() != branchIds.size()) {
            throw new ValidationFailedException("branchIds", EmployeeConstant.BRANCHES_DUPLICATE);
        }
        List<Branch> branches = branchRepository.findAllById(branchIds).stream().filter(Branch::isActive).toList();
        if (branches.size() != branchIds.size()) {
            throw new ValidationFailedException("branchIds", EmployeeConstant.BRANCHES_INVALID);
        }
        return branches;
    }

    /** No database CHECK for this rule (owner's choice 2026-12-23), so Java is the only place it is checked. */
    private static void checkDates(EmployeeRequest request) {
        boolean bothSet = request.getHireDate() != null && request.getEndDate() != null;
        if (bothSet && request.getEndDate().isBefore(request.getHireDate())) {
            throw new ValidationFailedException("endDate", EmployeeConstant.END_DATE_BEFORE_HIRE_DATE);
        }
    }

    private void checkCardIdentityIsFree(String cardIdentityNo, Long ownId) {
        if (cardIdentityNo == null) {
            return;
        }
        boolean taken = employeeRepository.findByCardIdentityNoIgnoringCase(cardIdentityNo)
                .filter(other -> !other.getId().equals(ownId))
                .isPresent();
        if (taken) {
            throw new ConflictException(ErrorCode.CARD_IDENTITY_TAKEN, "cardIdentityNo",
                    EmployeeConstant.CARD_IDENTITY_TAKEN);
        }
    }

    private boolean isLastActiveOwner(Employee employee) {
        return employee.isActive()
                && isOwner(employee.getRole())
                && employeeRepository.countActiveWithRole(RoleConstant.OWNER) == 1;
    }

    private static boolean isOwner(Role role) {
        return role != null && RoleConstant.OWNER.equals(role.getCode());
    }

    // --- saving ---------------------------------------------------------------------------------

    /** Fields that create and update copy the same way (role, name and gender are set by the caller). */
    private static void mapData(Employee employee, EmployeeRequest request) {
        employee.setFullNameEn(request.getFullNameEn());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setCardIdentityNo(request.getCardIdentityNo());
        employee.setPhone1(request.getPhone1());
        employee.setPhone2(request.getPhone2());
        employee.setAddress(request.getAddress());
        employee.setJobTitle(request.getJobTitle());
        employee.setHireDate(request.getHireDate());
        employee.setEndDate(request.getEndDate());
    }

    /**
     * Makes the employee's active links exactly these branches, without deleting rows: an old link of a chosen
     * branch is switched back on, a new branch gets a new row, and every other link is switched off.
     */
    private void replaceBranches(Employee employee, List<Branch> chosen) {
        Set<Long> chosenIds = chosen.stream().map(Branch::getId).collect(Collectors.toSet());
        List<EmployeeBranch> links = employeeBranchRepository.findByEmployeeId(employee.getId());
        Set<Long> linkedIds = new HashSet<>();
        for (EmployeeBranch link : links) {
            link.setActive(chosenIds.contains(link.getBranch().getId()));
            linkedIds.add(link.getBranch().getId());
        }
        List<EmployeeBranch> toSave = new ArrayList<>(links);
        for (Branch branch : chosen) {
            if (!linkedIds.contains(branch.getId())) {
                toSave.add(new EmployeeBranch(employee, branch));
            }
        }
        employeeBranchRepository.saveAllAndFlush(toSave);
    }

    // --- building the response ------------------------------------------------------------------

    private EmployeeResponse toResponse(Employee employee) {
        List<Long> ids = List.of(employee.getId());
        return toResponse(employee, loadBranches(ids), loadUsernames(ids));
    }

    private static EmployeeResponse toResponse(Employee employee, Map<Long, List<BranchSummary>> branches,
            Map<Long, String> usernames) {
        // An OWNER works in every branch, so the list stays empty even if old links exist.
        List<BranchSummary> ownBranches = isOwner(employee.getRole())
                ? List.of()
                : branches.getOrDefault(employee.getId(), List.of());
        return EmployeeResponse.from(employee, ownBranches, usernames.get(employee.getId()));
    }

    /** Employee id → their active branches (sorted by code), in one query. */
    private Map<Long, List<BranchSummary>> loadBranches(List<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<BranchSummary>> result = new HashMap<>();
        for (EmployeeBranchRow row : employeeBranchRepository.findActiveBranchesOf(employeeIds)) {
            BranchSummary branch = new BranchSummary(row.getBranchId(), row.getCode(), row.getName(), row.getNameEn());
            result.computeIfAbsent(row.getEmployeeId(), id -> new ArrayList<>()).add(branch);
        }
        return result;
    }

    /** Employee id → login name, in one query; employees without a login are not in the map. */
    private Map<Long, String> loadUsernames(List<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        return userAccountRepository.findUsernamesOf(employeeIds).stream()
                .collect(Collectors.toMap(EmployeeUsername::getEmployeeId, EmployeeUsername::getUsername));
    }

    private static void checkSortFields(Sort sort) {
        for (Sort.Order order : sort) {
            if (!EmployeeConstant.SORT_FIELDS.contains(order.getProperty())) {
                throw new ValidationFailedException("sort", EmployeeConstant.SORT_INVALID);
            }
        }
    }

    private static Pageable withIdTieBreak(Pageable pageable) {
        Sort sort = pageable.getSort().and(Sort.by(ID));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
