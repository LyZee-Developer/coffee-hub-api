package com.coffeehub.repository;

import com.coffeehub.model.RolePermission;
import com.coffeehub.model.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {
}
