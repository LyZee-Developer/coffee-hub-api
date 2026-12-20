package com.coffeehub.dto;

import com.coffeehub.enumeration.BranchCurrency;
import com.coffeehub.model.Branch;
import java.math.BigDecimal;
import java.time.Instant;

/** Contract 3. Never contains the business id. */
public record BranchResponse(
        Long id,
        String code,
        String name,
        String phone,
        String address,
        String city,
        String timezone,
        BranchCurrency currency,
        BigDecimal taxRate,
        BigDecimal latitude,
        BigDecimal longitude,
        String receiptFooter,
        boolean active,
        Instant createdAt,
        Instant updatedAt,
        EmployeeRef createdBy,
        EmployeeRef updatedBy) {

    /** {@code createdBy} / {@code updatedBy} are null when the branch has none (see the entity). */
    public static BranchResponse from(Branch branch, EmployeeRef createdBy, EmployeeRef updatedBy) {
        return new BranchResponse(branch.getId(), branch.getCode(), branch.getName(), branch.getPhone(),
                branch.getAddress(), branch.getCity(), branch.getTimezone(), branch.getCurrency(),
                branch.getTaxRate(), branch.getLatitude(), branch.getLongitude(), branch.getReceiptFooter(),
                branch.isActive(), branch.getCreatedAt(), branch.getUpdatedAt(), createdBy, updatedBy);
    }
}
