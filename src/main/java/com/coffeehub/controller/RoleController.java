package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.service.RoleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.ROLES)
public class RoleController {

    private final RoleService roleService;

    @GetMapping("/options")
    public ResponseEntity<ApiResponse<List<RoleSummary>>> options() {
        return ResponseEntity.ok(ApiResponse.success(roleService.findOptions()));
    }
}
