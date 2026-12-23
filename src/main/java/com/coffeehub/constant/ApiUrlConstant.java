package com.coffeehub.constant;

/** Every API base path in one place. Controllers use these in {@code @RequestMapping}. */
public interface ApiUrlConstant {
    String API = "/api/v1";

    String HEALTH = API + "/health";
    String AUTH = API + "/auth";
    String BUSINESS_SETTINGS = API + "/business-settings";
    String BRANCHES = API + "/branches";
    String EMPLOYEES = API + "/employees";
    String ROLES = API + "/roles";
}
