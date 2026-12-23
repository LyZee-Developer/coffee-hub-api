package com.coffeehub.constant;

/** Codes of the built-in roles in {@code roles.code} (rows are created from the UI; dev: DevDataSeeder). The Spring authority is {@code ROLE_} + the code. */
public interface RoleConstant {
    String ADMIN = "ADMIN";
    String OWNER = "OWNER";
    String MANAGER = "MANAGER";
    String CASHIER = "CASHIER";

    String AUTHORITY_PREFIX = "ROLE_";
}
