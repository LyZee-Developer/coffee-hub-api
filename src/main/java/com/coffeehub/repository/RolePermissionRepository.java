package com.coffeehub.repository;

import com.coffeehub.model.RolePermission;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    /** Every link of one role, active or not (to replace the set without deleting rows). */
    @EntityGraph(attributePaths = "permission")
    List<RolePermission> findByRoleId(Long roleId);

    /** What the role may do now: the link and the permission are both switched on. */
    @Query("""
            select p.code
            from RolePermission rp join rp.permission p
            where rp.role.id = :roleId
              and rp.active = true
              and p.active = true
            order by p.code
            """)
    List<String> findActiveCodesOf(@Param("roleId") Long roleId);
}
