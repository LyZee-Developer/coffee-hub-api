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

    @Query("select b from Branch b where lower(b.code) = lower(:code)")
    Optional<Branch> findByCodeIgnoringCase(@Param("code") String code);

    @Query("select b from Branch b where lower(b.name) = lower(:name)")
    Optional<Branch> findByNameIgnoringCase(@Param("name") String name);

    long countByActiveTrue();

    @Query("""
            select new com.coffeehub.dto.BranchSummary(b.id, b.code, b.name, b.nameEn)
            from Branch b
            where b.active = true
            order by lower(b.code), b.id
            """)
    List<BranchSummary> findAllActive();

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
