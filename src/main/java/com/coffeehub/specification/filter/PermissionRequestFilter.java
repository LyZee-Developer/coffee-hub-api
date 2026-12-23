package com.coffeehub.specification.filter;

/** Query parameters of {@code GET /permissions}; both are optional. */
public record PermissionRequestFilter(String q, Boolean active) {
}
