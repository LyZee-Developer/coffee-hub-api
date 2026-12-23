package com.coffeehub.repository;

import com.coffeehub.model.Employee;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    /** The list page: loads each employee's role in the same query (no extra query per row). */
    @Override
    @EntityGraph(attributePaths = "role")
    Page<Employee> findAll(Specification<Employee> spec, Pageable pageable);

    @Query("select e from Employee e where lower(e.cardIdentityNo) = lower(:cardIdentityNo)")
    Optional<Employee> findByCardIdentityNoIgnoringCase(@Param("cardIdentityNo") String cardIdentityNo);

    /** Active employees whose role has this code (e.g. "OWNER"). */
    @Query("select count(e) from Employee e where e.active = true and e.role.code = :roleCode")
    long countActiveWithRole(@Param("roleCode") String roleCode);
}
