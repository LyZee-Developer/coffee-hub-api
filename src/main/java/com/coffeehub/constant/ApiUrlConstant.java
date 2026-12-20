package com.coffeehub.constant;

/**
 * Every API base path in one place. Controllers use these in their mappings;
 * {@code SecurityConfig} uses the public lists below.
 */
public interface ApiUrlConstant {
    String API = "/api/v1";

    String HEALTH = API + "/health";

    String AUTH = API + "/auth";
    String AUTH_LOGIN = AUTH + "/login";
    String AUTH_ME = AUTH + "/me";
    String AUTH_CURRENT_BRANCH = AUTH + "/current-branch";
    String AUTH_LOGOUT = AUTH + "/logout";
    String AUTH_PASSWORD = AUTH + "/password";

    String EMPLOYEES = API + "/employees";
    String BRANCHES = API + "/branches";

    /** GET endpoints that can be called without signing in. */
    String[] PUBLIC_GET_URLS = {
        HEALTH
    };

    /** POST endpoints that can be called without a session (logout so that an expired session can still clear its cookie). */
    String[] PUBLIC_POST_URLS = {
        AUTH_LOGIN,
        AUTH_LOGOUT
    };

    /** The only state-changing endpoint that does not need the CSRF header (no session exists yet). */
    String[] CSRF_EXEMPT_POST_URLS = {
        AUTH_LOGIN
    };
}
