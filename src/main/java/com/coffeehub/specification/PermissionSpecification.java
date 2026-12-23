package com.coffeehub.specification;

import com.coffeehub.model.Permission;
import com.coffeehub.specification.filter.PermissionRequestFilter;
import com.coffeehub.util.StringUtils;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class PermissionSpecification {

    private static final char LIKE_ESCAPE = '\\';

    private PermissionSpecification() {
    }

    public static Specification<Permission> of(PermissionRequestFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            String text = StringUtils.stripToNull(filter.q());
            if (text != null) {
                predicates.add(matchesText(root, cb, text));
            }
            if (filter.active() != null) {
                predicates.add(cb.equal(root.get("active"), filter.active()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate matchesText(Root<Permission> root, CriteriaBuilder cb, String text) {
        String pattern = "%" + StringUtils.escapeLike(StringUtils.toLowerCase(text), LIKE_ESCAPE) + "%";
        return cb.or(
                cb.like(cb.lower(root.get("code")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("description")), pattern, LIKE_ESCAPE));
    }
}
