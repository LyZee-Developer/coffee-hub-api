package com.coffeehub.repository;

import com.coffeehub.dto.BranchSummary;
import com.coffeehub.model.Branch;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BranchRepository extends JpaRepository<Branch, Long>, JpaSpecificationExecutor<Branch> {

    /** One branch of this business; another business's id answers empty, like a missing one (contract 2). */
    @Query("select b from Branch b where b.id = :id and b.business.id = :businessId")
    Optional<Branch> findByIdAndBusinessId(@Param("id") Long id, @Param("businessId") Long businessId);

    @Query("select count(b) > 0 from Branch b where b.business.id = :businessId and lower(b.code) = lower(:code)")
    boolean existsByCodeIgnoringCase(@Param("businessId") Long businessId, @Param("code") String code);

    @Query("""
            select count(b) > 0 from Branch b
            where b.business.id = :businessId and lower(b.code) = lower(:code) and b.id <> :id
            """)
    boolean existsByCodeIgnoringCaseAndIdNot(@Param("businessId") Long businessId, @Param("code") String code,
            @Param("id") Long id);

    @Query("select count(b) > 0 from Branch b where b.business.id = :businessId and lower(b.name) = lower(:name)")
    boolean existsByNameIgnoringCase(@Param("businessId") Long businessId, @Param("name") String name);

    @Query("""
            select count(b) > 0 from Branch b
            where b.business.id = :businessId and lower(b.name) = lower(:name) and b.id <> :id
            """)
    boolean existsByNameIgnoringCaseAndIdNot(@Param("businessId") Long businessId, @Param("name") String name,
            @Param("id") Long id);

    @Query("select count(b) from Branch b where b.business.id = :businessId and b.active = true")
    long countActiveByBusiness(@Param("businessId") Long businessId);

    /** Owner: every active branch of the business (db-design 5.2). */
    @Query("""
            select new com.coffeehub.dto.BranchSummary(s.id, s.code, s.name)
            from Branch s
            where s.business.id = :businessId and s.active = true
            order by s.name, s.id
            """)
    List<BranchSummary> findActiveByBusiness(@Param("businessId") Long businessId);

    /** Non-owner: assigned active branches, still restricted to the session's business (db-design 5.2). */
    @Query("""
            select new com.coffeehub.dto.BranchSummary(s.id, s.code, s.name)
            from Branch s, EmployeeBranch es
            where es.id.employeeId = :employeeId
              and es.id.branchId = s.id
              and es.businessId = s.business.id
              and s.business.id = :businessId
              and s.active = true
            order by s.name, s.id
            """)
    List<BranchSummary> findActiveAssigned(@Param("employeeId") Long employeeId, @Param("businessId") Long businessId);

    /**
     * Of the given ids, the branches of this business that are active (db-design 5.1). Branches of another business and
     * unknown ids are simply absent from the result.
     */
    @Query("""
            select new com.coffeehub.dto.BranchSummary(s.id, s.code, s.name)
            from Branch s
            where s.business.id = :businessId and s.active = true and s.id in :ids
            order by lower(s.name), s.id
            """)
    List<BranchSummary> findActiveByBusinessAndIdIn(@Param("businessId") Long businessId,
            @Param("ids") Collection<Long> ids);
}
