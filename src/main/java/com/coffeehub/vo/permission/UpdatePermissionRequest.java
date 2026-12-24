package com.coffeehub.vo.permission;

import com.coffeehub.constant.PermissionConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of {@code PUT /permissions/{code}}. No {@code code}: it never changes after creation. */
@Getter
@Setter
@NoArgsConstructor
public class UpdatePermissionRequest {

    private String parentCode;

    @NotBlank(message = PermissionConstant.DESCRIPTION_REQUIRED)
    @Size(max = 255, message = PermissionConstant.TOO_LONG)
    private String description;
}
