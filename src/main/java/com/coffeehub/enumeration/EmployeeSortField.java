package com.coffeehub.enumeration;

public enum EmployeeSortField {
    FULL_NAME("fullName"),
    EMAIL("email"),
    ROLE("role"),
    CREATED_AT("createdAt");

    private final String key;

    EmployeeSortField(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static EmployeeSortField fromKey(String key) {
        for (EmployeeSortField field : values()) {
            if (field.key.equals(key)) {
                return field;
            }
        }
        throw new IllegalArgumentException("Unknown sort field.");
    }
}
