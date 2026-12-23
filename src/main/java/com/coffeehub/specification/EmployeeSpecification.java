package com.coffeehub.specification;

import com.coffeehub.model.Employee;
import com.coffeehub.model.EmployeeBranch;
import com.coffeehub.model.UserAccount;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.util.StringUtils;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class EmployeeSpecification {

    private static final char LIKE_ESCAPE = '\\';

    private EmployeeSpecification() {
    }

    public static Specification<Employee> of(EmployeeRequestFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            String text = StringUtils.stripToNull(filter.q());
            if (text != null) {
                predicates.add(matchesText(root, cb, text));
            }
            if (filter.roleId() != null) {
                predicates.add(cb.equal(root.get("role").get("id"), filter.roleId()));
            }
            if (filter.branchId() != null) {
                predicates.add(cb.exists(activeLinkTo(root, query, cb, filter.branchId())));
            }
            if (filter.active() != null) {
                predicates.add(cb.equal(root.get("active"), filter.active()));
            }
            if (filter.hasLogin() != null) {
                Predicate hasLogin = cb.exists(loginOf(root, query, cb));
                predicates.add(filter.hasLogin() ? hasLogin : cb.not(hasLogin));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate matchesText(Root<Employee> root, CriteriaBuilder cb, String text) {
        String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
        return cb.or(
                cb.like(cb.lower(root.get("employeeCode")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("fullName")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("fullNameEn")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("phone1")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("phone2")), pattern, LIKE_ESCAPE));
    }

    /** An active employee_branches row between this employee and the branch. */
    private static Subquery<Long> activeLinkTo(Root<Employee> root, CriteriaQuery<?> query, CriteriaBuilder cb,
            Long branchId) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<EmployeeBranch> link = subquery.from(EmployeeBranch.class);
        return subquery.select(link.get("id")).where(
                cb.equal(link.get("employee"), root),
                cb.equal(link.get("branch").get("id"), branchId),
                cb.isTrue(link.get("active")));
    }

    /** The employee's row in user_accounts (at most one). */
    private static Subquery<Long> loginOf(Root<Employee> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<UserAccount> account = subquery.from(UserAccount.class);
        return subquery.select(account.get("id")).where(cb.equal(account.get("employee"), root));
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
