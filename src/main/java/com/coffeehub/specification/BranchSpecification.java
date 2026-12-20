package com.coffeehub.specification;

import com.coffeehub.model.Branch;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.util.StringUtils;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class BranchSpecification {

    private static final char LIKE_ESCAPE = '\\';

    private BranchSpecification() {
    }

    public static Specification<Branch> of(BranchRequestFilter filter) {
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

    private static Predicate matchesText(Root<Branch> root, CriteriaBuilder cb, String text) {
        String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
        return cb.or(
                cb.like(cb.lower(root.get("code")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("nameEn")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("city")), pattern, LIKE_ESCAPE));
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
