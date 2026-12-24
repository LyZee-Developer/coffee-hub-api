package com.coffeehub.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The permissions inside one permission: active ones only, sorted by code. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PermissionItemsResponse {

    private String permissionCode;
    private List<String> itemCodes;
}
