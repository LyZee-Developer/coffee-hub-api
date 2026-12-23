package com.coffeehub.constant;

/** Rules and messages for staff logins (contract Phase 5). */
public interface UserAccountConstant {

    /** Letters, digits and @ only (owner's choice 2026-12-23, U2), checked after trimming. */
    String USERNAME_REGEX = "[A-Za-z0-9@]{3,50}";
    int PASSWORD_MIN_LENGTH = 8;
    int PASSWORD_MAX_LENGTH = AuthConstant.PASSWORD_MAX_LENGTH;
    /** BCrypt only uses the first 72 bytes, and sign-in refuses longer passwords, so a new one must fit. */
    int PASSWORD_MAX_BYTES = 72;

    String USERNAME_REQUIRED = "Enter a username.";
    String USERNAME_INVALID = "Username is 3–50 letters, digits or @.";
    String PASSWORD_REQUIRED = "Enter a password.";
    String PASSWORD_LENGTH = "Password is {min}–{max} characters.";
    String PASSWORD_TOO_LONG = "Password is too long.";
    String PASSWORD_SAME_AS_USERNAME = "Password cannot be the same as the username.";
    String ENABLED_REQUIRED = "Choose true or false.";

    String USERNAME_TAKEN = "Another login already has this username.";
    String USER_ACCOUNT_EXISTS = "This employee already has a login.";
    String EMPLOYEE_INACTIVE = "This employee is deactivated, so a login cannot be created.";
}
