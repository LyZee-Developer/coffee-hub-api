package com.coffeehub.constant;

import java.util.Set;

public interface EmployeeConstant {

    String TOO_LONG = "Use at most {max} characters.";
    String FULL_NAME_REQUIRED = "Enter the full name.";
    String GENDER_REQUIRED = "Choose a gender.";
    String DATE_OF_BIRTH_IN_PAST = "Date of birth must be in the past.";
    String ROLE_REQUIRED = "Choose a role.";
    String ROLE_INVALID = "Choose an active role.";
    String BRANCHES_REQUIRED = "Choose at least one branch.";
    String BRANCHES_INVALID = "Choose active branches only.";
    String BRANCHES_DUPLICATE = "Choose each branch only once.";
    String END_DATE_BEFORE_HIRE_DATE = "End date cannot be before the hire date.";
    String CARD_IDENTITY_TAKEN = "Another employee already has this ID card number.";
    String LAST_ACTIVE_OWNER = "This is the last active owner, so this change is not allowed.";

    Set<String> SORT_FIELDS = Set.of("employeeCode", "fullName", "hireDate", "createdAt");
    String SORT_INVALID = "Sort by employeeCode, fullName, hireDate or createdAt, optionally followed by ,asc or ,desc.";
    String DEFAULT_SORT = "employeeCode";
}
