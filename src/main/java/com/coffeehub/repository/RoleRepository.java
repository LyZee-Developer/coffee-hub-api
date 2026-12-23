package com.coffeehub.repository;

import com.coffeehub.model.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoleRepository extends JpaRepository<Role, Long>, JpaSpecificationExecutor<Role> {

    /** lower() on both sides so the query can use the unique index uk_roles_code_lower. */
    @Query("select r from Role r where lower(r.code) = lower(:code)")
    Optional<Role> findByCodeIgnoringCase(@Param("code") String code);

    /** Active roles for the employee form's role picker, sorted by code. */
    List<Role> findByActiveTrueOrderByCodeAsc();
}
