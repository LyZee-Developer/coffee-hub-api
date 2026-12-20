package com.coffeehub.repository;

import com.coffeehub.dto.BranchSummary;
import com.coffeehub.model.Branch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BranchRepository extends JpaRepository<Branch, Long>, JpaSpecificationExecutor<Branch> {

    /** lower() on both sides so the query can use the unique index uk_branches_code_lower. */
    @Query("select b from Branch b where lower(b.code) = lower(:code)")
    Optional<Branch> findByCodeIgnoringCase(@Param("code") String code);

    /** OWNER: every active branch, sorted by code. */
    @Query("""
            select new com.coffeehub.dto.BranchSummary(b.id, b.code, b.name, b.nameEn)
            from Branch b
            where b.active = true
            order by lower(b.code), b.id
            """)
    List<BranchSummary> findAllActive();

    /** Everyone else: active branches with an active employee_branches row for this employee, sorted by code. */
    @Query("""
            select new com.coffeehub.dto.BranchSummary(b.id, b.code, b.name, b.nameEn)
            from EmployeeBranch eb join eb.branch b
            where eb.employee.id = :employeeId
              and eb.active = true
              and b.active = true
            order by lower(b.code), b.id
            """)
    List<BranchSummary> findActiveAssignedTo(@Param("employeeId") Long employeeId);
}
