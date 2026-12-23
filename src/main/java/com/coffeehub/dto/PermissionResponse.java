package com.coffeehub.dto;

import com.coffeehub.model.Permission;
import com.coffeehub.util.DateUtils;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One permission; {@code parentCode} is null for a top-level one. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PermissionResponse {

    private String code;
    private String parentCode;
    private String description;
    private boolean active;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    public static PermissionResponse from(Permission permission) {
        Permission parent = permission.getParent();
        return new PermissionResponse(
                permission.getCode(),
                parent == null ? null : parent.getCode(),
                permission.getDescription(),
                permission.isActive(),
                DateUtils.toUtcInstant(permission.getCreatedAt()),
                permission.getCreatedBy(),
                DateUtils.toUtcInstant(permission.getUpdatedAt()),
                permission.getUpdatedBy());
    }
}
