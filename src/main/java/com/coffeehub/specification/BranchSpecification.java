package com.coffeehub.specification;

import com.coffeehub.enumeration.BranchStatus;
import com.coffeehub.model.Branch;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.util.StringUtils;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Where-clause of the branch list. A predicate is added only when the filter has a value. */
public final class BranchSpecification {

    /** LIKE escape character (same choice as the employee search). */
    static final char ESCAPE = '!';

    private BranchSpecification() {
    }

    /** Always limited to {@code businessId}: the business comes from the session, never from the request. */
    public static Specification<Branch> of(Long businessId, BranchRequestFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("business").get("id"), businessId));
            if (filter.search() != null) {
                String pattern = "%" + StringUtils.escapeLike(filter.search().toLowerCase(Locale.ROOT), ESCAPE) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
                        cb.like(cb.lower(root.get("code")), pattern, ESCAPE)));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("active"), filter.status() == BranchStatus.ACTIVE));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
