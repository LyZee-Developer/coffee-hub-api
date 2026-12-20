package com.coffeehub.enumeration;

import org.springframework.data.domain.Sort;

/**
 * Whitelist of the sort keys of the branch list (contract 4.1): the raw {@code sort} text never reaches the query.
 * Text columns sort ignoring case; {@code createdAt} is a timestamp.
 */
public enum BranchSortField {
    NAME("name", "name", true),
    CODE("code", "code", true),
    CITY("city", "city", true),
    CREATED_AT("createdAt", "createdAt", false);

    private final String key;
    private final String property;
    private final boolean ignoreCase;

    BranchSortField(String key, String property, boolean ignoreCase) {
        this.key = key;
        this.property = property;
        this.ignoreCase = ignoreCase;
    }

    public String key() {
        return key;
    }

    /** The Spring Data order for this field, in the direction the client asked for. */
    public Sort.Order toOrder(boolean descending) {
        Sort.Order order = descending ? Sort.Order.desc(property) : Sort.Order.asc(property);
        return ignoreCase ? order.ignoreCase() : order;
    }

    public static BranchSortField fromKey(String key) {
        for (BranchSortField field : values()) {
            if (field.key.equals(key)) {
                return field;
            }
        }
        throw new IllegalArgumentException("Unknown sort field.");
    }
}
