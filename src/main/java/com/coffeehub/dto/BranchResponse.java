package com.coffeehub.dto;

import com.coffeehub.model.Branch;
import com.coffeehub.util.DateUtils;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BranchResponse {

    private Long id;
    private String code;
    private String name;
    private String nameEn;
    private String phone;
    private String address;
    private String city;
    private boolean active;
    private long employeeCount;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    public static BranchResponse from(Branch branch, long employeeCount) {
        return new BranchResponse(
                branch.getId(),
                branch.getCode(),
                branch.getName(),
                branch.getNameEn(),
                branch.getPhone(),
                branch.getAddress(),
                branch.getCity(),
                branch.isActive(),
                employeeCount,
                DateUtils.toUtcInstant(branch.getCreatedAt()),
                branch.getCreatedBy(),
                DateUtils.toUtcInstant(branch.getUpdatedAt()),
                branch.getUpdatedBy());
    }
}
