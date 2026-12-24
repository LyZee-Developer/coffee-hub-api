package com.coffeehub.repository;

import com.coffeehub.model.PermissionItem;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PermissionItemRepository extends JpaRepository<PermissionItem, Long> {

    @EntityGraph(attributePaths = "item")
    List<PermissionItem> findByPermissionCode(String permissionCode);

    @EntityGraph(attributePaths = {"permission", "item"})
    List<PermissionItem> findByActiveTrue();

    @Query("""
            select i.code
            from PermissionItem pi join pi.item i
            where pi.permission.code = :permissionCode
              and pi.active = true
              and i.active = true
            order by i.code
            """)
    List<String> findActiveItemCodesOf(@Param("permissionCode") String permissionCode);
}
