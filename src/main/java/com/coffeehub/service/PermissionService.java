package com.coffeehub.service;

import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.specification.filter.PermissionRequestFilter;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.permission.CreatePermissionRequest;
import com.coffeehub.vo.permission.UpdatePermissionRequest;
import java.util.List;

public interface PermissionService {

    List<PermissionResponse> findAll(PermissionRequestFilter filter);

    PermissionResponse findByCode(String code);

    PermissionResponse create(CreatePermissionRequest request);

    PermissionResponse update(String code, UpdatePermissionRequest request);

    PermissionResponse changeStatus(String code, StatusRequest request);
}
