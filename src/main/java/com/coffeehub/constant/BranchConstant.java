package com.coffeehub.constant;

import java.util.Set;

public interface BranchConstant {

    String CODE_REGEX = "[A-Za-z0-9-]+";

    String TOO_LONG = "Use at most {max} characters.";
    String CODE_REQUIRED = "Enter the branch code.";
    String CODE_INVALID = "Code can only have letters, digits and -.";
    String NAME_REQUIRED = "Enter the branch name.";
    String CODE_TAKEN = "Another branch already has this code.";
    String NAME_TAKEN = "Another branch already has this name.";
    String LAST_ACTIVE_BRANCH = "This is the only active branch, so it cannot be deactivated.";

    Set<String> SORT_FIELDS = Set.of("code", "name", "createdAt");
    String SORT_INVALID = "Sort by code, name or createdAt, optionally followed by ,asc or ,desc.";
    String DEFAULT_SORT = "code";
}
