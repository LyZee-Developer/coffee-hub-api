package com.coffeehub.vo.permission;

import com.coffeehub.constant.PermissionConstant;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of {@code PUT /permissions/{code}/items}: the complete new list; an empty list takes everything out. */
@Getter
@Setter
@NoArgsConstructor
public class PermissionItemsRequest {

    @NotNull(message = PermissionConstant.PERMISSION_CODES_REQUIRED)
    private List<@NotNull(message = PermissionConstant.PERMISSION_CODES_INVALID) String> itemCodes;
}
