package com.coffeehub.constant;

public interface AuthConstant {
    String SESSION_COOKIE = "CH_SESSION";
    String CSRF_COOKIE = "XSRF-TOKEN";
    String CSRF_HEADER = "X-XSRF-TOKEN";

    String CLAIM_EMPLOYEE = "emp";
    String CLAIM_BRANCH = "branch";

    String EMAIL_REQUIRED = "Enter your email.";
    String EMAIL_INVALID = "Enter a valid email address.";
    String PASSWORD_REQUIRED = "Enter your password.";
    String BRANCH_REQUIRED = "Choose a branch.";
    String BRANCH_INVALID = "Choose a valid branch.";

    String DETAIL_INVALID_CREDENTIALS = "Email or password is incorrect.";
    String DETAIL_ACCOUNT_LOCKED = "This account is temporarily locked.";
    String DETAIL_ACCOUNT_DISABLED = "This account is disabled.";
    String DETAIL_BRANCH_NOT_ALLOWED = "You cannot use this branch.";
    String DETAIL_PASSWORD_CHANGE_REQUIRED = "Set your own password first.";
    String DETAIL_INVALID_CURRENT_PASSWORD = "The current password is incorrect.";

    String CURRENT_PASSWORD_REQUIRED = "Enter your current password.";
    String CURRENT_PASSWORD_TOO_LONG = "Password is too long.";
    String NEW_PASSWORD_REQUIRED = "Enter a new password.";
    String NEW_PASSWORD_LENGTH = "The new password must be at least 8 characters.";
    String PASSWORD_TOO_LONG_BYTES = "Use at most 72 characters.";
    String NEW_PASSWORD_SAME = "Choose a password different from the current one.";
}
