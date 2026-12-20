package com.coffeehub.service.impl.employee;

import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.dto.EmployeeLoginResponse;
import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.exception.EmailTakenException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.SelfChangeNotAllowedException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.exception.ValidationFailedException.FieldIssue;
import com.coffeehub.model.Employee;
import com.coffeehub.model.EmployeeBranch;
import com.coffeehub.model.EmployeeBranchId;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BusinessRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.EmployeeBranchRepository;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.EmployeeService;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.view.EmployeeRow;
import com.coffeehub.view.EmployeeBranchRow;
import com.coffeehub.vo.employee.EmployeeRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logs employee ids only: never names, emails, phones or passwords. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserAccountRepository accountRepository;
    private final BranchRepository branchRepository;
    private final EmployeeBranchRepository employeeBranchRepository;
    private final BusinessRepository businessRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    // --- reads ----------------------------------------------------------------------------------

    /** Three queries whatever the page size: the page, the count, and the branches of the page's employees. */
    @Override
    public PageResponse<EmployeeResponse> findAll(AuthenticatedUser actor, EmployeeRequestFilter filter) {
        var page = employeeRepository.search(actor.businessId(), filter);
        Map<Long, List<BranchSummary>> branchesByEmployee =
                branchesOf(page.getContent().stream().map(EmployeeRow::id).toList());
        Instant now = Instant.now(clock);
        return PageResponse.from(page,
                row -> toResponse(row, branchesByEmployee.getOrDefault(row.id(), List.of()), now));
    }

    @Override
    public EmployeeResponse findById(AuthenticatedUser actor, Long id) {
        Employee employee = getOneOrThrow(actor, id);
        return respond(employee, accountOf(employee).orElse(null));
    }

    // --- create / update ------------------------------------------------------------------------

    @Override
    @Transactional
    public EmployeeResponse create(AuthenticatedUser actor, EmployeeRequest.Create request) {
        Long businessId = actor.businessId();
        Set<Long> branchIds = new LinkedHashSet<>(request.branchIds());

        List<FieldIssue> issues = new ArrayList<>();
        if (request.role() == EmployeeRole.OWNER) {
            issues.add(new FieldIssue("role", EmployeeConstant.ROLE_INVALID));
        }
        List<BranchSummary> branches = branchIds.isEmpty() ? List.of()
                : branchRepository.findActiveByBusinessAndIdIn(businessId, branchIds);
        if (branchIds.isEmpty() || branches.size() != branchIds.size()) {
            issues.add(new FieldIssue("branchIds",
                    branchIds.isEmpty() ? EmployeeConstant.BRANCHES_REQUIRED : EmployeeConstant.BRANCHES_NOT_ALLOWED));
        }
        if (!issues.isEmpty()) {
            throw new ValidationFailedException(issues);
        }
        if (employeeRepository.existsByEmailIgnoringCase(request.email())) {
            throw new EmailTakenException();
        }

        Instant now = Instant.now(clock);
        try {
            Employee employee = employeeRepository.save(new Employee(businessRepository.getReferenceById(businessId),
                    request.fullName(), request.email(), request.phone(), request.role(), true));
            UserAccount account = new UserAccount(employee, passwordEncoder.encode(request.temporaryPassword()),
                    true, now);
            account.setMustChangePassword(true);
            account = accountRepository.save(account);
            employeeBranchRepository.saveAll(assignments(employee.getId(), businessId, branchIds));
            log.info("Employee {} created in business {} by employee {}", employee.getId(), businessId,
                    actor.employeeId());
            return toResponse(EmployeeRow.of(employee, account), branches, now);
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex); // two concurrent creates with the same email
        }
    }

    @Override
    @Transactional
    public EmployeeResponse update(AuthenticatedUser actor, Long id, EmployeeRequest.Update request) {
        Employee employee = getOneOrThrow(actor, id);
        Long businessId = actor.businessId();
        boolean ownerRecord = employee.getRole() == EmployeeRole.OWNER;
        Set<Long> requested = new LinkedHashSet<>(request.branchIds());
        Set<Long> current = new HashSet<>();
        Set<Long> toAdd = new LinkedHashSet<>();

        if (ownerRecord) {
            if (request.role() != EmployeeRole.OWNER || !requested.isEmpty()) {
                throw new SelfChangeNotAllowedException();
            }
        } else {
            current.addAll(employeeBranchRepository.findBranchIds(id));
            toAdd.addAll(requested);
            toAdd.removeAll(current); // a branch already assigned may stay even if it has become inactive
            List<FieldIssue> issues = new ArrayList<>();
            if (request.role() == EmployeeRole.OWNER) {
                issues.add(new FieldIssue("role", EmployeeConstant.ROLE_INVALID));
            }
            if (requested.isEmpty()) {
                issues.add(new FieldIssue("branchIds", EmployeeConstant.BRANCHES_REQUIRED));
            } else if (!toAdd.isEmpty()
                    && branchRepository.findActiveByBusinessAndIdIn(businessId, toAdd).size() != toAdd.size()) {
                issues.add(new FieldIssue("branchIds", EmployeeConstant.BRANCHES_NOT_ALLOWED));
            }
            if (!issues.isEmpty()) {
                throw new ValidationFailedException(issues);
            }
        }
        if (employeeRepository.existsByEmailIgnoringCaseAndIdNot(request.email(), id)) {
            throw new EmailTakenException();
        }

        try {
            employee.setFullName(request.fullName());
            employee.setEmail(request.email());
            employee.setPhone(request.phone());
            if (!ownerRecord) {
                employee.setRole(request.role());
                // A diff, never delete-all + insert-all: unchanged pairs are not touched (db-design 5.2).
                Set<Long> toRemove = new HashSet<>(current);
                toRemove.removeAll(requested);
                if (!toRemove.isEmpty()) {
                    employeeBranchRepository.deleteByEmployeeIdAndBranchIdIn(id, toRemove);
                }
                if (!toAdd.isEmpty()) {
                    employeeBranchRepository.saveAll(assignments(id, businessId, toAdd));
                }
            }
            employeeRepository.saveAndFlush(employee); // also fills updated_at before the response is built
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex);
        }
        log.info("Employee {} updated by employee {}", id, actor.employeeId());
        return respond(employee, accountOf(employee).orElse(null));
    }

    // --- state and account actions --------------------------------------------------------------

    @Override
    @Transactional
    public EmployeeResponse changeStatus(AuthenticatedUser actor, Long id, EmployeeRequest.ChangeStatus request) {
        Employee employee = getOneOrThrow(actor, id);
        refuseOwnerOrSelf(actor, employee);
        employee.setActive(request.active());
        employeeRepository.saveAndFlush(employee);
        log.info("Employee {} set active={} by employee {}", id, request.active(), actor.employeeId());
        return respond(employee, accountOf(employee).orElse(null));
    }

    @Override
    @Transactional
    public EmployeeResponse changeLoginStatus(AuthenticatedUser actor, Long id,
            EmployeeRequest.ChangeLoginStatus request) {
        Employee employee = getOneOrThrow(actor, id);
        refuseOwnerOrSelf(actor, employee);
        UserAccount account = accountOrThrow(employee);
        account.setEnabled(request.enabled());
        accountRepository.saveAndFlush(account);
        log.info("Employee {} login set enabled={} by employee {}", id, request.enabled(), actor.employeeId());
        return respond(employee, account);
    }

    @Override
    @Transactional
    public EmployeeResponse resetPassword(AuthenticatedUser actor, Long id, EmployeeRequest.PasswordReset request) {
        Employee employee = getOneOrThrow(actor, id);
        refuseOwnerOrSelf(actor, employee);
        UserAccount account = accountOrThrow(employee);
        account.setPasswordHash(passwordEncoder.encode(request.temporaryPassword()));
        account.setPasswordChangedAt(Instant.now(clock)); // ends the employee's sessions
        account.setMustChangePassword(true);
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);
        // enabled / active are deliberately left alone: a reset never re-enables a login
        accountRepository.saveAndFlush(account);
        log.info("Employee {} password reset by employee {}", id, actor.employeeId());
        return respond(employee, account);
    }

    @Override
    @Transactional
    public EmployeeResponse unlock(AuthenticatedUser actor, Long id) {
        Employee employee = getOneOrThrow(actor, id); // allowed on any record, the owner's own included
        UserAccount account = accountOrThrow(employee);
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);
        accountRepository.saveAndFlush(account);
        log.info("Employee {} unlocked by employee {}", id, actor.employeeId());
        return respond(employee, account);
    }

    // --- helpers --------------------------------------------------------------------------------

    private Employee getOneOrThrow(AuthenticatedUser actor, Long id) {
        return employeeRepository.findByIdAndBusinessId(id, actor.businessId())
                .orElseThrow(ResourceNotFoundException::new);
    }

    private java.util.Optional<UserAccount> accountOf(Employee employee) {
        return accountRepository.findByEmployeeId(employee.getId());
    }

    private UserAccount accountOrThrow(Employee employee) {
        return accountOf(employee).orElseThrow(ResourceNotFoundException::new);
    }

    /** status, login-status and password-reset are refused on any OWNER record and on the caller's own (B1, B3). */
    private static void refuseOwnerOrSelf(AuthenticatedUser actor, Employee employee) {
        if (employee.getRole() == EmployeeRole.OWNER || employee.getId() == actor.employeeId()) {
            throw new SelfChangeNotAllowedException();
        }
    }

    private static List<EmployeeBranch> assignments(Long employeeId, Long businessId, Collection<Long> branchIds) {
        return branchIds.stream()
                .map(branchId -> new EmployeeBranch(new EmployeeBranchId(employeeId, branchId), businessId))
                .toList();
    }

    private EmployeeResponse respond(Employee employee, UserAccount account) {
        List<BranchSummary> branches = branchesOf(List.of(employee.getId())).getOrDefault(employee.getId(), List.of());
        return toResponse(EmployeeRow.of(employee, account), branches, Instant.now(clock));
    }

    /** One query for any number of employees, grouped by employee and sorted by branch name. */
    private Map<Long, List<BranchSummary>> branchesOf(Collection<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<BranchSummary>> byEmployee = new LinkedHashMap<>();
        for (EmployeeBranchRow row : employeeBranchRepository.findBranchRows(employeeIds)) {
            byEmployee.computeIfAbsent(row.employeeId(), key -> new ArrayList<>())
                    .add(new BranchSummary(row.branchId(), row.branchCode(), row.branchName()));
        }
        return byEmployee;
    }

    private static EmployeeResponse toResponse(EmployeeRow row, List<BranchSummary> branches, Instant now) {
        boolean locked = row.lockedUntil() != null && now.isBefore(row.lockedUntil());
        EmployeeLoginResponse login = new EmployeeLoginResponse(
                Boolean.TRUE.equals(row.enabled()),
                locked,
                locked ? row.lockedUntil() : null,
                Boolean.TRUE.equals(row.mustChangePassword()),
                row.lastLoginAt());
        return new EmployeeResponse(row.id(), row.fullName(), row.email(), row.phone(), row.role(),
                Boolean.TRUE.equals(row.active()), branches, login, row.createdAt(), row.updatedAt());
    }

    /** A unique violation on lower(email) (the race the pre-check cannot see) becomes the same 409. */
    private static RuntimeException translate(DataIntegrityViolationException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && EmployeeConstant.EMAIL_UNIQUE_INDEX.equalsIgnoreCase(violation.getConstraintName())) {
                return new EmailTakenException();
            }
            String message = cause.getMessage();
            if (message != null && message.contains(EmployeeConstant.EMAIL_UNIQUE_INDEX)) {
                return new EmailTakenException();
            }
        }
        return ex;
    }
}
