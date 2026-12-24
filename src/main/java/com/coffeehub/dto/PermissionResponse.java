package com.coffeehub.dto;

import com.coffeehub.model.Permission;
import com.coffeehub.util.DateUtils;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One permission. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PermissionResponse {

    private String code;
    private String description;
    private boolean active;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(
                permission.getCode(),
                permission.getDescription(),
                permission.isActive(),
                DateUtils.toUtcInstant(permission.getCreatedAt()),
                permission.getCreatedBy(),
                DateUtils.toUtcInstant(permission.getUpdatedAt()),
                permission.getUpdatedBy());
    }
}
