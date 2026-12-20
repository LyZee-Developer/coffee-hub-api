package com.coffeehub.model;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A branch a non-owner employee may use. Plain ids, no associations; the database enforces both foreign keys.
 * An OWNER needs no rows: the owner sees every active branch.
 */
@Entity
@Table(name = "employee_branches")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmployeeBranch {

    @EmbeddedId
    private EmployeeBranchId id;

    public EmployeeBranch(EmployeeBranchId id) {
        this.id = id;
    }
}
