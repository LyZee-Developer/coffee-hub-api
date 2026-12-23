package com.coffeehub.constant;

public interface AuthConstant {

    /** Same rule as the database check ck_user_accounts_username_format (after trimming). */
    String USERNAME_REGEX = "[A-Za-z0-9._-]{3,50}";
    int PASSWORD_MAX_LENGTH = 128;

    String USERNAME_REQUIRED = "Enter your username.";
    String USERNAME_INVALID = "Username is 3–50 letters, digits, dot, dash or underscore.";
    String PASSWORD_REQUIRED = "Enter your password.";
    String PASSWORD_TOO_LONG = "Password is too long.";

    String DETAIL_INVALID_CREDENTIALS = "Username or password is incorrect.";
    String DETAIL_ACCOUNT_LOCKED = "This account is temporarily locked.";
    String DETAIL_ACCOUNT_DISABLED = "This account is disabled.";
}
