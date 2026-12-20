package com.coffeehub.repository;

import com.coffeehub.model.EmployeeBranch;
import com.coffeehub.model.EmployeeBranchId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeBranchRepository extends JpaRepository<EmployeeBranch, EmployeeBranchId> {
}
