package com.coffeehub.constant;

/** Every API base path in one place. Controllers use these in {@code @RequestMapping}. */
public interface ApiUrlConstant {
    String API = "/api/v1";

    String HEALTH = API + "/health";
    String AUTH = API + "/auth";
    String BUSINESS_SETTINGS = API + "/business-settings";
    String BRANCHES = API + "/branches";
    String EMPLOYEES = API + "/employees";
    String USER_ACCOUNT = EMPLOYEES + "/{employeeId}/user-account";
    String ROLES = API + "/roles";
    String PERMISSIONS = API + "/permissions";
    String USER_ACCOUNTS = API + "/user-accounts";
    String USER_PERMISSIONS = API + "/user-permissions";
}
