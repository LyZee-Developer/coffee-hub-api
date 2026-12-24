package com.coffeehub.constant;

/** Rules and messages for permissions (permission-api-design.md). */
public interface PermissionConstant {

    // 2–50 characters; words joined by single dots, e.g. employee.view. A code of only dots ("..") would break
    // the URL /permissions/{code}, so a dot must stand between words.
    String CODE_REGEX = "(?=.{2,50}$)[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)*";
    String SORT_FIELD = "code";

    String CODE_REQUIRED = "Enter the permission code.";
    String CODE_INVALID = "Code is 2–50 letters, digits or _, with single dots between words.";
    String DESCRIPTION_REQUIRED = "Enter a description.";
    String TOO_LONG = "Use at most {max} characters.";
    String PERMISSION_CODES_REQUIRED = "Send the list of permission codes.";
    String PERMISSION_CODES_INVALID = "Choose active permissions only.";
    String PERMISSION_CODES_DUPLICATE = "Choose each permission only once.";

    String CODE_TAKEN = "Another permission already has this code.";
    String ROLE_PROTECTED = "This role always has every permission, so its permissions cannot be changed.";
}
