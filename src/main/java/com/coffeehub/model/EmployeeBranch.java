package com.coffeehub.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Assignment of an employee to a branch. Plain ids, no associations: the composite FKs through business_id are
 * enforced by the database. {@code business_id} always comes from the employee's business, never from a request.
 */
@Entity
@Table(name = "employee_branches")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmployeeBranch {

    @EmbeddedId
    private EmployeeBranchId id;

    @Column(name = "business_id", nullable = false, updatable = false)
    private Long businessId;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    public EmployeeBranch(EmployeeBranchId id, Long businessId) {
        this.id = id;
        this.businessId = businessId;
    }
}
