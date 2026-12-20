package com.coffeehub.constant;

public interface AuthConstant {
    String SESSION_COOKIE = "CH_SESSION";
    String CSRF_COOKIE = "XSRF-TOKEN";
    String CSRF_HEADER = "X-XSRF-TOKEN";

    String CLAIM_EMPLOYEE = "emp";
    String CLAIM_ROLE = "role";
    String CLAIM_BRANCH = "branch";

    /** Same rule as the database check ck_user_accounts_username_format (after trimming). */
    String USERNAME_REGEX = "[A-Za-z0-9._-]{3,50}";

    String USERNAME_REQUIRED = "Enter your username.";
    String USERNAME_INVALID = "Username is 3–50 letters, digits, dot, dash or underscore.";
    String PASSWORD_REQUIRED = "Enter your password.";
    String PASSWORD_TOO_LONG = "Password is too long.";
    String BRANCH_REQUIRED = "Choose a branch.";
    String BRANCH_INVALID = "Choose a valid branch.";

    String DETAIL_INVALID_CREDENTIALS = "Username or password is incorrect.";
    String DETAIL_ACCOUNT_LOCKED = "This account is temporarily locked.";
    String DETAIL_ACCOUNT_DISABLED = "This account is disabled.";
    String DETAIL_BRANCH_NOT_ALLOWED = "You cannot use this branch.";
}
