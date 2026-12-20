package com.coffeehub.repository;

import com.coffeehub.model.EmployeeBranch;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeBranchRepository extends JpaRepository<EmployeeBranch, Long> {


    interface BranchEmployeeCount {
        Long getBranchId();

        Long getEmployeeCount();
    }

    @Query("""
            select eb.branch.id as branchId, count(eb) as employeeCount
            from EmployeeBranch eb
            where eb.branch.id in :branchIds
              and eb.active = true
              and eb.employee.active = true
            group by eb.branch.id
            """)
    List<BranchEmployeeCount> countActiveEmployees(@Param("branchIds") Collection<Long> branchIds);
}
