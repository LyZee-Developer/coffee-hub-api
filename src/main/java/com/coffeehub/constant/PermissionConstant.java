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
    String PARENT_INVALID = "Choose an active parent permission.";
    String PARENT_IS_ITSELF_OR_BELOW = "The parent cannot be this permission or one below it.";
    String PERMISSION_CODES_REQUIRED = "Send the list of permission codes.";
    String PERMISSION_CODES_INVALID = "Choose active permissions only.";
    String PERMISSION_CODES_DUPLICATE = "Choose each permission only once.";
    String PERMISSION_CODES_EMPTY = "Choose at least one permission.";
    String USER_ACCOUNT_REQUIRED = "Choose a user account.";
    String USER_ACCOUNT_INVALID = "Choose an existing user account.";
    String ITEM_IS_ITSELF = "A permission cannot be an item of itself.";
    String ITEM_MAKES_CIRCLE = "One of these permissions already contains this permission.";

    String CODE_TAKEN = "Another permission already has this code.";
    String HAS_ACTIVE_CHILDREN = "Switch off the permissions below this one first.";
    String PARENT_INACTIVE = "Switch on the parent permission first.";
    String ROLE_PROTECTED = "This role always has every permission, so its permissions cannot be changed.";
}
