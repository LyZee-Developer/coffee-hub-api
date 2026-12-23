package com.coffeehub.repository;

import com.coffeehub.model.EmployeeBranch;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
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

    /**
     * One row of {@link #findActiveBranchesOf}: an employee id and one of their branches. Spring Data fills the
     * getters from the query's aliases ({@code as employeeId} → {@code getEmployeeId()}, …).
     */
    interface EmployeeBranchRow {
        Long getEmployeeId();

        Long getBranchId();

        String getCode();

        String getName();

        String getNameEn();
    }

    /** Active links to active branches of these employees, sorted by branch code: one query for a whole page. */
    @Query("""
            select eb.employee.id as employeeId, b.id as branchId, b.code as code, b.name as name, b.nameEn as nameEn
            from EmployeeBranch eb join eb.branch b
            where eb.employee.id in :employeeIds
              and eb.active = true
              and b.active = true
            order by lower(b.code), b.id
            """)
    List<EmployeeBranchRow> findActiveBranchesOf(@Param("employeeIds") Collection<Long> employeeIds);

    /** Every link of one employee, active or not (to replace the set without deleting rows). */
    @EntityGraph(attributePaths = "branch")
    List<EmployeeBranch> findByEmployeeId(Long employeeId);
}
