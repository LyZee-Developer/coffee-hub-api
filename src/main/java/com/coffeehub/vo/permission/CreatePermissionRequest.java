package com.coffeehub.vo.permission;

import com.coffeehub.constant.PermissionConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreatePermissionRequest {

    @NotBlank(message = PermissionConstant.CODE_REQUIRED)
    @Pattern(regexp = PermissionConstant.CODE_REGEX, message = PermissionConstant.CODE_INVALID)
    private String code;

    private String parentCode;

    @NotBlank(message = PermissionConstant.DESCRIPTION_REQUIRED)
    @Size(max = 255, message = PermissionConstant.TOO_LONG)
    private String description;
}
