package com.coffeehub.repository;

import com.coffeehub.model.Permission;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface PermissionRepository extends JpaRepository<Permission, String>, JpaSpecificationExecutor<Permission> {

    @Query("select p.code from Permission p where p.active = true order by p.code")
    List<String> findActiveCodes();
}
