package com.coffeehub.constant;

/** Codes of the seeded rows in {@code roles.code}. The Spring authority is {@code ROLE_} + the code. */
public interface RoleConstant {
    String OWNER = "OWNER";
    String MANAGER = "MANAGER";
    String CASHIER = "CASHIER";

    String AUTHORITY_PREFIX = "ROLE_";
}
