package com.coffeehub.repository;

import com.coffeehub.enumeration.EmployeeStatus;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.util.StringUtils;
import com.coffeehub.view.EmployeeRow;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

/**
 * Two queries: the page (employee left-joined 1:1 to its account, so paging is never distorted) and the count with
 * the same filters. The branch filter is an {@code exists} subquery, never a join, so nobody is listed twice. No
 * collection is fetched here: the branches of the page come from one more query (see {@code EmployeeBranchRepository}).
 * The {@code order by} text comes only from the whitelist in {@link #orderBy}; every value is a bound parameter.
 */
@RequiredArgsConstructor
public class EmployeeSearchRepositoryImpl implements EmployeeSearchRepository {

    /** LIKE escape character; chosen over backslash so no layer (Java, HQL, SQL) needs a second escaping level. */
    static final char ESCAPE = '!';

    private static final String SELECT_PAGE = """
            select new com.coffeehub.view.EmployeeRow(e.id, e.fullName, e.email, e.phone, e.role, e.active,
                   e.createdAt, e.updatedAt, ua.enabled, ua.lockedUntil, ua.mustChangePassword, ua.lastLoginAt)
            from Employee e left join UserAccount ua on ua.employee = e
            """;
    private static final String SELECT_COUNT = "select count(e) from Employee e ";

    private final EntityManager entityManager;

    @Override
    public Page<EmployeeRow> search(Long businessId, EmployeeRequestFilter filter) {
        PageRequest pageable = PageRequest.of(filter.page(), filter.size());

        TypedQuery<EmployeeRow> pageQuery = entityManager.createQuery(pageHql(filter), EmployeeRow.class);
        bind(pageQuery, businessId, filter);
        long offset = Math.min((long) filter.page() * filter.size(), Integer.MAX_VALUE);
        pageQuery.setFirstResult((int) offset);
        pageQuery.setMaxResults(filter.size());
        List<EmployeeRow> rows = pageQuery.getResultList();

        TypedQuery<Long> countQuery = entityManager.createQuery(countHql(filter), Long.class);
        bind(countQuery, businessId, filter);
        long total = countQuery.getSingleResult();

        return new PageImpl<>(rows, pageable, total);
    }

    static String pageHql(EmployeeRequestFilter filter) {
        return SELECT_PAGE + where(filter) + " order by " + orderBy(filter);
    }

    static String countHql(EmployeeRequestFilter filter) {
        return SELECT_COUNT + where(filter);
    }

    private static String where(EmployeeRequestFilter filter) {
        StringBuilder where = new StringBuilder("where e.business.id = :businessId");
        if (filter.search() != null) {
            where.append(" and (lower(e.fullName) like :pattern escape '").append(ESCAPE).append("'")
                    .append(" or lower(e.email) like :pattern escape '").append(ESCAPE).append("')");
        }
        if (filter.role() != null) {
            where.append(" and e.role = :role");
        }
        if (filter.status() != null) {
            where.append(" and e.active = :active");
        }
        if (filter.branchId() != null) {
            where.append(" and exists (select 1 from EmployeeBranch es"
                    + " where es.id.employeeId = e.id and es.id.branchId = :branchId)");
        }
        return where.toString();
    }

    /** Whitelist: the direction applies to the first key, the id always breaks ties ascending (db-design 4.3). */
    private static String orderBy(EmployeeRequestFilter filter) {
        String key = switch (filter.sortField()) {
            case FULL_NAME -> "lower(e.fullName)";
            case EMAIL -> "lower(e.email)";
            case ROLE -> "case e.role when com.coffeehub.enumeration.EmployeeRole.OWNER then 0"
                    + " when com.coffeehub.enumeration.EmployeeRole.MANAGER then 1 else 2 end";
            case CREATED_AT -> "e.createdAt";
        };
        return key + (filter.descending() ? " desc" : " asc") + ", e.id asc";
    }

    private static void bind(TypedQuery<?> query, Long businessId, EmployeeRequestFilter filter) {
        query.setParameter("businessId", businessId);
        if (filter.search() != null) {
            query.setParameter("pattern", "%" + StringUtils.escapeLike(filter.search().toLowerCase(Locale.ROOT), ESCAPE) + "%");
        }
        if (filter.role() != null) {
            query.setParameter("role", filter.role());
        }
        if (filter.status() != null) {
            query.setParameter("active", filter.status() == EmployeeStatus.ACTIVE);
        }
        if (filter.branchId() != null) {
            query.setParameter("branchId", filter.branchId());
        }
    }
}
