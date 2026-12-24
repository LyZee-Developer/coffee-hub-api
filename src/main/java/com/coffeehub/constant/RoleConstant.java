package com.coffeehub.constant;

import java.util.List;

/** Codes of the built-in roles in {@code roles.code} (rows are created from the UI; dev: DevDataSeeder). The Spring authority is {@code ROLE_} + the code. */
public interface RoleConstant {
    String ADMIN = "ADMIN";
    String OWNER = "OWNER";
    String MANAGER = "MANAGER";
    String CASHIER = "CASHIER";

    /** These roles always have every permission, so their permissions cannot be changed. */
    List<String> WITH_ALL_PERMISSIONS = List.of(ADMIN, OWNER);

    String AUTHORITY_PREFIX = "ROLE_";
}
