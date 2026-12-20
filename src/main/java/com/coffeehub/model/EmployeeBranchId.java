package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmployeeBranchId implements Serializable {

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    public EmployeeBranchId(Long employeeId, Long branchId) {
        this.employeeId = employeeId;
        this.branchId = branchId;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EmployeeBranchId other
                && Objects.equals(employeeId, other.employeeId)
                && Objects.equals(branchId, other.branchId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId, branchId);
    }
}
