package com.coffeehub.constant;

public interface EmployeeConstant {
    String FULL_NAME_REQUIRED = "Enter the employee's full name.";
    String FULL_NAME_TOO_LONG = "The name can have at most 150 characters.";
    String EMAIL_REQUIRED = "Enter an email address.";
    String EMAIL_INVALID = "Enter a valid email address.";
    String PHONE_TOO_LONG = "The phone number can have at most 32 characters.";
    String ROLE_REQUIRED = "Choose a role.";
    String ROLE_INVALID = "Choose Manager or Cashier.";
    String BRANCHES_REQUIRED = "Choose at least one branch.";
    String BRANCH_INVALID = "Choose a valid branch.";
    String BRANCHES_NOT_ALLOWED = "Choose only active branches of your business.";
    String TEMP_PASSWORD_REQUIRED = "Enter a temporary password.";
    String TEMP_PASSWORD_LENGTH = "The temporary password must be at least 8 characters.";
    String STATUS_REQUIRED = "Choose active or inactive.";
    String LOGIN_STATUS_REQUIRED = "Choose enabled or disabled.";
    String SEARCH_TOO_LONG = "The search text can have at most 100 characters.";
    String PAGE_INVALID = "The page must be 0 or more.";
    String SIZE_INVALID = "The size must be between 1 and 100.";
    String SORT_INVALID = "Sort by fullName, email, role or createdAt, then ,asc or ,desc.";
    String FILTER_ID_INVALID = "Choose a valid branch.";

    String EMAIL_TAKEN = "Another employee already uses this email.";
    String DETAIL_SELF_CHANGE = "This change is not allowed on this employee.";

    /** Name of the unique index on lower(email) (db-design). Used to recognise a duplicate-email race. */
    String EMAIL_UNIQUE_INDEX = "uk_employees_email_lower";
}
