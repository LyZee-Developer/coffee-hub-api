package com.coffeehub.service;

import com.coffeehub.dto.PermissionItemsResponse;
import com.coffeehub.vo.permission.PermissionItemsRequest;

public interface PermissionItemService {

    PermissionItemsResponse findByPermissionCode(String permissionCode);

    PermissionItemsResponse replace(String permissionCode, PermissionItemsRequest request);
}
