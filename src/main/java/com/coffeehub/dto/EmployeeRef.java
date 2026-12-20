package com.coffeehub.dto;

/** Who did something (contract 3: {@code createdBy} / {@code updatedBy}). */
public record EmployeeRef(Long id, String fullName) {
}
