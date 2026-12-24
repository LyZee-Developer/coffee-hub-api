package com.coffeehub.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.dto.RolePermissionsResponse;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.service.RolePermissionService;
import com.coffeehub.service.RoleService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = RoleController.class)
@Import(SecurityConfig.class)
class RoleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RoleService service;

    @MockitoBean
    private RolePermissionService rolePermissionService;

    @Test
    void options_returnsTheActiveRolesAsAList() throws Exception {
        when(service.findOptions()).thenReturn(List.of(
                new RoleSummary(3L, "CASHIER", "អ្នកគិតលុយ", "Cashier"),
                new RoleSummary(1L, "OWNER", "ម្ចាស់ហាង", null)));

        mockMvc.perform(get("/api/v1/roles/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("CASHIER"))
                .andExpect(jsonPath("$.data[1].code").value("OWNER"));
    }

    @Test
    void getPermissions_returnsTheContractFields() throws Exception {
        when(rolePermissionService.findByRoleId(3L))
                .thenReturn(new RolePermissionsResponse(3L, "CASHIER", false, List.of("employee_view"), List.of("employee_view", "item_view")));

        mockMvc.perform(get("/api/v1/roles/3/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleId").value(3))
                .andExpect(jsonPath("$.data.roleCode").value("CASHIER"))
                .andExpect(jsonPath("$.data.allPermissions").value(false))
                .andExpect(jsonPath("$.data.permissionCodes[0]").value("employee_view"))
                .andExpect(jsonPath("$.data.allowedCodes[1]").value("item_view"));
    }

    @Test
    void replacePermissions_missingList_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/roles/3/permissions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("permissionCodes"));
        verify(rolePermissionService, never()).replace(any(), any());
    }

    @Test
    void replacePermissions_emptyListIsAllowed() throws Exception {
        when(rolePermissionService.replace(eq(3L), any()))
                .thenReturn(new RolePermissionsResponse(3L, "CASHIER", false, List.of(), List.of()));

        mockMvc.perform(put("/api/v1/roles/3/permissions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionCodes\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissionCodes").isEmpty());
    }
}
